import { ApiError, type Envelope } from './api';

const BASE = process.env.NEXT_PUBLIC_API_BASE ?? '';

export type MediaAsset = {
  id: string;
  kind: string;
  url: string;
  originalName: string | null;
  mimeType: string;
  bytes: number;
  width: number | null;
  height: number | null;
  createdAt: string;
};

/**
 * Multipart upload. Kept apart from the JSON client because the browser must set the multipart
 * boundary itself — setting Content-Type by hand breaks the request.
 */
export async function uploadMedia(file: File, kind: string, accessToken: string | null): Promise<MediaAsset> {
  const form = new FormData();
  form.append('file', file);

  const res = await fetch(`${BASE}/api/v1/me/media?kind=${encodeURIComponent(kind)}`, {
    method: 'POST',
    body: form,
    headers: accessToken ? { Authorization: `Bearer ${accessToken}` } : undefined,
  });

  if (!res.ok) {
    let message = `Upload failed (${res.status})`;
    try {
      const body = await res.json();
      if (typeof body?.message === 'string') message = body.message;
    } catch {
      // keep the status message
    }
    throw new ApiError(res.status, message);
  }

  const body = (await res.json()) as Envelope<MediaAsset>;
  return body.data;
}
