/**
 * Typed client for the Raviranjan.OS API.
 *
 * Tokens live in localStorage because the backend authenticates with a Bearer header and sets no
 * cookie. That is XSS-exposed by design; the durable fix is an httpOnly session cookie issued by
 * the backend, which is tracked in docs/SECURITY_ARCHITECTURE.md.
 */

const BASE = process.env.NEXT_PUBLIC_API_BASE ?? '';

const ACCESS_KEY = 'ros.access';
const REFRESH_KEY = 'ros.refresh';

export type Envelope<T> = {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
};

export type Page<T> = {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
};

export class ApiError extends Error {
  readonly status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
    this.name = 'ApiError';
  }
}

export function getAccessToken(): string | null {
  if (typeof window === 'undefined') return null;
  return window.localStorage.getItem(ACCESS_KEY);
}

export function getRefreshToken(): string | null {
  if (typeof window === 'undefined') return null;
  return window.localStorage.getItem(REFRESH_KEY);
}

export function storeTokens(accessToken: string, refreshToken: string) {
  window.localStorage.setItem(ACCESS_KEY, accessToken);
  window.localStorage.setItem(REFRESH_KEY, refreshToken);
}

export function clearTokens() {
  if (typeof window === 'undefined') return;
  window.localStorage.removeItem(ACCESS_KEY);
  window.localStorage.removeItem(REFRESH_KEY);
}

let refreshHandler: (() => Promise<boolean>) | null = null;

export function setRefreshHandler(handler: (() => Promise<boolean>) | null) {
  refreshHandler = handler;
}

async function rawRequest(path: string, init: RequestInit, token: string | null): Promise<Response> {
  const headers = new Headers(init.headers);
  if (!headers.has('Content-Type') && init.body) headers.set('Content-Type', 'application/json');
  if (token) headers.set('Authorization', `Bearer ${token}`);
  return fetch(`${BASE}${path}`, { ...init, headers, cache: 'no-store' });
}

async function readMessage(res: Response): Promise<string> {
  try {
    const body = await res.json();
    return typeof body?.message === 'string' ? body.message : `Request failed (${res.status})`;
  } catch {
    return `Request failed (${res.status})`;
  }
}

/**
 * Calls the API and unwraps the envelope. A 401 triggers one silent refresh and one retry, except
 * for the auth endpoints themselves where a 401 is a real answer (bad credentials).
 */
export async function api<T>(path: string, init: RequestInit = {}, allowRefresh = true): Promise<T> {
  const res = await rawRequest(path, init, getAccessToken());

  if (res.status === 401 && allowRefresh && refreshHandler) {
    const refreshed = await refreshHandler();
    if (refreshed) {
      const retried = await rawRequest(path, init, getAccessToken());
      if (!retried.ok) throw new ApiError(retried.status, await readMessage(retried));
      return unwrap<T>(retried);
    }
  }

  if (!res.ok) throw new ApiError(res.status, await readMessage(res));
  return unwrap<T>(res);
}

async function unwrap<T>(res: Response): Promise<T> {
  if (res.status === 204) return undefined as T;
  const body = (await res.json()) as Envelope<T> | T;
  if (body && typeof body === 'object' && 'data' in (body as Envelope<T>)) {
    return (body as Envelope<T>).data;
  }
  return body as T;
}

export const auth = {
  login: (identifier: string, password: string) =>
    api<Session>('/api/v1/account/login', {
      method: 'POST',
      body: JSON.stringify({ identifier, password }),
    }, false),
  register: (input: { email: string; username: string; password: string; displayName?: string }) =>
    api<User>('/api/v1/account/register', { method: 'POST', body: JSON.stringify(input) }, false),
  verifyEmail: (token: string) =>
    api<User>('/api/v1/account/verify-email', { method: 'POST', body: JSON.stringify({ token }) }, false),
  resend: (email: string) =>
    api<void>('/api/v1/account/resend-verification', { method: 'POST', body: JSON.stringify({ email }) }, false),
  forgotPassword: (email: string) =>
    api<void>('/api/v1/account/forgot-password', { method: 'POST', body: JSON.stringify({ email }) }, false),
  refresh: (token: string) =>
    api<Session>('/api/v1/account/refresh', { method: 'POST', body: JSON.stringify({ token }) }, false),
  me: () => api<User>('/api/v1/account/me'),
  logout: (token: string) =>
    api<void>('/api/v1/account/logout', { method: 'POST', body: JSON.stringify({ token }) }, false),
};

export type User = {
  id: string;
  email: string;
  username: string;
  displayName: string | null;
  status: string;
  emailVerified: boolean;
  roles: string[];
  createdAt: string;
};

export type Session = {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
};

export type SocialLink = {
  id?: string;
  platform: string;
  url: string;
  handle?: string | null;
  iconKey?: string | null;
  displayOrder?: number;
  visible?: boolean;
};

export type Profile = {
  id?: string;
  fullName: string;
  headline: string;
  bio: string;
  avatarUrl?: string | null;
  location?: string | null;
  email?: string | null;
  phone?: string | null;
  availableForHire: boolean;
  currentFocus?: string | null;
  resumeUrl?: string | null;
  socialLinks?: SocialLink[];
};

export type Experience = {
  id?: string;
  company: string;
  role: string;
  employmentType?: string;
  location?: string | null;
  startDate: string;
  endDate?: string | null;
  current: boolean;
  description?: string | null;
  responsibilities?: string | null;
  technologies?: string | null;
  displayOrder?: number;
};

export type Education = {
  id?: string;
  institution: string;
  degree: string;
  field: string;
  startDate: string;
  endDate?: string | null;
  grade?: string | null;
  description?: string | null;
  displayOrder?: number;
};

export type Skill = {
  id?: string;
  name: string;
  description?: string | null;
  proficiency: number;
  featured?: boolean;
  displayOrder?: number;
  categoryId?: string | null;
};

export type Achievement = {
  id?: string;
  title: string;
  organization: string;
  category?: string | null;
  date: string;
  description?: string | null;
  proofUrl?: string | null;
  featured?: boolean;
  displayOrder?: number;
};

export type Certification = {
  id?: string;
  title: string;
  issuer: string;
  issueDate: string;
  expiryDate?: string | null;
  credentialId?: string | null;
  credentialUrl?: string | null;
  featured?: boolean;
  displayOrder?: number;
};

export type Project = {
  id?: string;
  slug?: string;
  title: string;
  shortSummary: string;
  fullDescription: string;
  category?: string | null;
  status?: string;
  featured?: boolean;
  displayOrder?: number;
  liveDemoUrl?: string | null;
  githubRepoUrl?: string | null;
};
