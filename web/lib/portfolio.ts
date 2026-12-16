/** Shape of a published portfolio snapshot, as returned by /api/public/portfolios/{username}. */

export type SnapshotSocialLink = {
  id?: string;
  platform: string;
  url: string;
  handle?: string | null;
  iconKey?: string | null;
  visible?: boolean;
};

export type SnapshotProject = {
  id: string;
  slug: string;
  title: string;
  shortSummary: string;
  fullDescription?: string | null;
  category?: string | null;
  featured?: boolean;
  displayOrder?: number;
  liveDemoUrl?: string | null;
  githubRepoUrl?: string | null;
  featuredImageUrl?: string | null;
};

export type SnapshotExperience = {
  id?: string;
  company: string;
  role: string;
  employmentType?: string;
  location?: string | null;
  startDate: string;
  endDate?: string | null;
  current?: boolean;
  description?: string | null;
  responsibilities?: string | null;
  technologies?: string | null;
};

export type SnapshotEducation = {
  id?: string;
  institution: string;
  degree: string;
  field: string;
  startDate: string;
  endDate?: string | null;
  grade?: string | null;
  description?: string | null;
};

export type SnapshotSkill = {
  id?: string;
  name: string;
  proficiency?: number;
  featured?: boolean;
  categoryName?: string | null;
  yearsExperience?: number | null;
};

export type SnapshotAchievement = {
  id?: string;
  title: string;
  organization: string;
  category?: string | null;
  date: string;
  description?: string | null;
  proofUrl?: string | null;
};

export type SnapshotCertification = {
  id?: string;
  title: string;
  issuer: string;
  issueDate: string;
  expiryDate?: string | null;
  credentialUrl?: string | null;
  credentialId?: string | null;
};

export type PortfolioSnapshot = {
  username: string;
  displayName?: string | null;
  fullName?: string | null;
  headline?: string | null;
  bio?: string | null;
  avatarUrl?: string | null;
  location?: string | null;
  contactEmail?: string | null;
  resumeUrl?: string | null;
  currentFocus?: string | null;
  availableForHire?: boolean;
  socialLinks?: SnapshotSocialLink[];
  projects?: SnapshotProject[];
  experiences?: SnapshotExperience[];
  education?: SnapshotEducation[];
  skills?: SnapshotSkill[];
  achievements?: SnapshotAchievement[];
  certifications?: SnapshotCertification[];
  templateSlug?: string | null;
  generatedAt?: string;
  version?: number;
};

export type PublicationStatus = {
  status: 'DRAFT' | 'PUBLISHED' | 'UNPUBLISHED';
  version: number;
  publishedAt: string | null;
  publicPath: string;
  hasUnpublishedChanges: boolean;
};

/** Absolute base for server-side fetches. On Vercel the dashboard rewrites /api itself. */
export const SERVER_API_BASE =
  process.env.API_BASE ?? process.env.NEXT_PUBLIC_API_BASE ?? 'http://localhost:8080';

import { resolveSiteUrl } from './site-url.mjs';

// Validated: a blank or localhost value must never produce a sitemap full of empty or local URLs.
export const SITE_URL = resolveSiteUrl(process.env.NEXT_PUBLIC_SITE_URL, {
  nodeEnv: process.env.NODE_ENV,
});

export async function fetchPublished(username: string): Promise<PortfolioSnapshot | null> {
  try {
    const res = await fetch(
      `${SERVER_API_BASE}/api/public/portfolios/${encodeURIComponent(username)}`,
      { cache: 'no-store' },
    );
    if (!res.ok) return null;
    const body = await res.json();
    return (body?.data ?? null) as PortfolioSnapshot | null;
  } catch {
    return null;
  }
}

export async function fetchPreview(username: string, token: string): Promise<PortfolioSnapshot | null> {
  try {
    const res = await fetch(
      `${SERVER_API_BASE}/api/public/portfolios/${encodeURIComponent(username)}/preview?token=${encodeURIComponent(token)}`,
      { cache: 'no-store' },
    );
    if (!res.ok) return null;
    const body = await res.json();
    return (body?.data ?? null) as PortfolioSnapshot | null;
  } catch {
    return null;
  }
}

export async function fetchPublishedUsernames(): Promise<string[]> {
  try {
    const res = await fetch(`${SERVER_API_BASE}/api/public/portfolios/sitemap`, { cache: 'no-store' });
    if (!res.ok) return [];
    const body = await res.json();
    return (body?.data?.usernames ?? []) as string[];
  } catch {
    return [];
  }
}
