/**
 * Resolves the public origin used for canonical URLs, the sitemap and robots.txt.
 *
 * Written as plain JavaScript so it can be tested with `node --test` without adding a test
 * framework. The bug this replaces: `process.env.NEXT_PUBLIC_SITE_URL ?? 'http://localhost:3000'`
 * treats an empty string as a valid value, so a Netlify variable that exists but is blank produced
 * `<loc></loc>` and relative paths in the sitemap.
 */

/** The origin to use when the environment does not provide a usable one. */
export const FALLBACK_SITE_URL = 'https://developero.netlify.app';

/**
 * @param {string | undefined | null} raw the configured value
 * @param {{ nodeEnv?: string }} [options]
 * @returns {string} an origin with no trailing slash
 */
export function resolveSiteUrl(raw, options = {}) {
  const nodeEnv = options.nodeEnv ?? 'production';
  const value = typeof raw === 'string' ? raw.trim() : '';

  if (value === '') {
    return FALLBACK_SITE_URL;
  }

  let parsed;
  try {
    parsed = new URL(value);
  } catch {
    return FALLBACK_SITE_URL;
  }

  if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
    return FALLBACK_SITE_URL;
  }

  const host = parsed.hostname;
  const isLocal = host === 'localhost' || host === '127.0.0.1' || host === '::1' || host.endsWith('.local');

  // A localhost origin is fine while developing, but it must never reach a production build:
  // a sitemap full of localhost URLs is worse than a documented fallback.
  if (isLocal && nodeEnv === 'production') {
    return FALLBACK_SITE_URL;
  }

  return `${parsed.protocol}//${parsed.host}`;
}

/**
 * Joins a path onto an origin, always producing an absolute URL.
 * @param {string} origin
 * @param {string} path
 */
export function absoluteUrl(origin, path) {
  const base = origin.endsWith('/') ? origin.slice(0, -1) : origin;
  if (!path || path === '/') {
    return base;
  }
  return `${base}${path.startsWith('/') ? path : `/${path}`}`;
}
