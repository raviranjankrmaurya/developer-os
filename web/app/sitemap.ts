import type { MetadataRoute } from 'next';
import { SITE_URL, fetchPublishedUsernames } from '@/lib/portfolio';

export const dynamic = 'force-dynamic';

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const usernames = await fetchPublishedUsernames();
  const now = new Date();

  return [
    { url: SITE_URL, lastModified: now, changeFrequency: 'weekly', priority: 1 },
    ...usernames.map((username) => ({
      url: `${SITE_URL}/u/${username}`,
      lastModified: now,
      changeFrequency: 'weekly' as const,
      priority: 0.8,
    })),
  ];
}
