import { test } from 'node:test';
import assert from 'node:assert/strict';
import { FALLBACK_SITE_URL, absoluteUrl, resolveSiteUrl } from '../lib/site-url.mjs';

test('an unset value falls back to the documented production origin', () => {
  assert.equal(resolveSiteUrl(undefined), FALLBACK_SITE_URL);
});

test('an empty string falls back — this is the bug that produced <loc></loc>', () => {
  assert.equal(resolveSiteUrl(''), FALLBACK_SITE_URL);
  assert.equal(resolveSiteUrl('   '), FALLBACK_SITE_URL);
});

test('localhost never reaches a production build', () => {
  assert.equal(resolveSiteUrl('http://localhost:3000', { nodeEnv: 'production' }), FALLBACK_SITE_URL);
  assert.equal(resolveSiteUrl('http://127.0.0.1:3000', { nodeEnv: 'production' }), FALLBACK_SITE_URL);
  // ...but it is honoured while developing.
  assert.equal(resolveSiteUrl('http://localhost:3000', { nodeEnv: 'development' }), 'http://localhost:3000');
});

test('a valid origin is kept, without a trailing slash or path', () => {
  assert.equal(resolveSiteUrl('https://developero.netlify.app'), 'https://developero.netlify.app');
  assert.equal(resolveSiteUrl('https://developero.netlify.app/'), 'https://developero.netlify.app');
  assert.equal(resolveSiteUrl('https://example.com/some/path'), 'https://example.com');
});

test('malformed and non-http values fall back instead of producing broken XML', () => {
  assert.equal(resolveSiteUrl('not a url'), FALLBACK_SITE_URL);
  assert.equal(resolveSiteUrl('ftp://example.com'), FALLBACK_SITE_URL);
});

test('every sitemap entry becomes an absolute URL', () => {
  const origin = 'https://developero.netlify.app';
  assert.equal(absoluteUrl(origin, '/'), origin);
  assert.equal(absoluteUrl(origin, '/features'), `${origin}/features`);
  assert.equal(absoluteUrl(`${origin}/`, '/pricing'), `${origin}/pricing`);
  assert.equal(absoluteUrl(origin, 'faq'), `${origin}/faq`);
});
