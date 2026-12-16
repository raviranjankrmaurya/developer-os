import type { MetadataRoute } from 'next';
import { SITE_URL, fetchPublishedUsernames } from '@/lib/portfolio';

export const dynamic = 'force-dynamic';

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const usernames = await fetchPublishedUsernames();
  const now = new Date();

  const publicPages = ['/features', '/templates', '/pricing', '/about', '/faq', '/contact'];

  return [
    { url: SITE_URL, lastModified: now, changeFrequency: 'weekly', priority: 1 },
    ...publicPages.map((path) => ({
      url: `${SITE_URL}${path}`,
      lastModified: now,
      changeFrequency: 'monthly' as const,
      priority: 0.7,
    })),
    ...usernames.map((username) => ({
      url: `${SITE_URL}/u/${username}`,
      lastModified: now,
      changeFrequency: 'weekly' as const,
      priority: 0.8,
    })),
  ];
}
