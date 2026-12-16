import type { MetadataRoute } from 'next';
import { SITE_URL } from '@/lib/portfolio';
import { absoluteUrl } from '@/lib/site-url.mjs';

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        userAgent: '*',
        allow: ['/', '/u/', '/features', '/templates', '/pricing', '/about', '/faq', '/contact'],
        // Private surfaces: the dashboard and the account flows are never indexed.
        disallow: [
          '/dashboard',
          '/login',
          '/register',
          '/verify-email',
          '/checkout',
          '/forgot-password',
          '/reset-password',
        ],
      },
    ],
    // Absolute, as the specification requires: a relative sitemap line is ignored by crawlers.
    sitemap: absoluteUrl(SITE_URL, '/sitemap.xml'),
    host: SITE_URL,
  };
}
