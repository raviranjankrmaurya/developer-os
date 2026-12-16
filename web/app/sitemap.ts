import type { MetadataRoute } from 'next';
import { SITE_URL, fetchPublishedUsernames } from '@/lib/portfolio';
import { absoluteUrl } from '@/lib/site-url.mjs';

export const dynamic = 'force-dynamic';

const PUBLIC_PAGES = ['/features', '/templates', '/pricing', '/about', '/faq', '/contact'];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const now = new Date();

  // A failing API must not break the sitemap: the public pages still belong in it.
  let usernames: string[] = [];
  try {
    usernames = await fetchPublishedUsernames();
  } catch {
    usernames = [];
  }

  return [
    { url: absoluteUrl(SITE_URL, '/'), lastModified: now, changeFrequency: 'weekly', priority: 1 },
    ...PUBLIC_PAGES.map((path) => ({
      url: absoluteUrl(SITE_URL, path),
      lastModified: now,
      changeFrequency: 'monthly' as const,
      priority: 0.7,
    })),
    // Only published portfolios are returned by the API; drafts and unpublished ones never appear.
    ...usernames.filter(Boolean).map((username) => ({
      url: absoluteUrl(SITE_URL, `/u/${encodeURIComponent(username)}`),
      lastModified: now,
      changeFrequency: 'weekly' as const,
      priority: 0.8,
    })),
  ];
}
