import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { resolveTemplate } from '@/components/portfolio';
import { SITE_URL, fetchPreview, fetchPublished, type PortfolioSnapshot } from '@/lib/portfolio';

export const dynamic = 'force-dynamic';

type Params = { username: string };
type Search = { preview?: string };

async function load(username: string, preview?: string): Promise<PortfolioSnapshot | null> {
  return preview ? fetchPreview(username, preview) : fetchPublished(username);
}

export async function generateMetadata({
  params,
  searchParams,
}: {
  params: Params;
  searchParams: Search;
}): Promise<Metadata> {
  const isPreview = Boolean(searchParams.preview);
  const portfolio = await load(params.username, searchParams.preview);

  if (!portfolio) {
    return { title: 'Portfolio not found', robots: { index: false, follow: false } };
  }

  const name = portfolio.fullName ?? portfolio.displayName ?? portfolio.username;
  const title = portfolio.headline ? `${name} — ${portfolio.headline}` : name;
  const description = (portfolio.bio ?? portfolio.headline ?? `${name} on Raviranjan.OS`).slice(0, 300);
  const canonical = `${SITE_URL}/u/${portfolio.username}`;

  return {
    title,
    description,
    alternates: { canonical },
    // A preview is private: never index it, and never let it compete with the published page.
    robots: isPreview ? { index: false, follow: false } : { index: true, follow: true },
    openGraph: {
      type: 'profile',
      title,
      description,
      url: canonical,
      siteName: 'Raviranjan.OS',
      images: portfolio.avatarUrl ? [{ url: portfolio.avatarUrl, alt: name }] : undefined,
    },
    twitter: {
      card: portfolio.avatarUrl ? 'summary_large_image' : 'summary',
      title,
      description,
    },
  };
}

export default async function PublicPortfolioPage({
  params,
  searchParams,
}: {
  params: Params;
  searchParams: Search;
}) {
  const portfolio = await load(params.username, searchParams.preview);
  if (!portfolio) notFound();

  const name = portfolio.fullName ?? portfolio.displayName ?? portfolio.username;
  const structuredData = {
    '@context': 'https://schema.org',
    '@type': 'Person',
    name,
    alternateName: portfolio.username,
    description: portfolio.bio ?? portfolio.headline ?? undefined,
    url: `${SITE_URL}/u/${portfolio.username}`,
    image: portfolio.avatarUrl ?? undefined,
    jobTitle: portfolio.headline ?? undefined,
    address: portfolio.location ? { '@type': 'PostalAddress', addressLocality: portfolio.location } : undefined,
    email: portfolio.contactEmail ? `mailto:${portfolio.contactEmail}` : undefined,
    sameAs: (portfolio.socialLinks ?? []).map((link) => link.url),
  };

  return (
    <main className="pf-page">
      {searchParams.preview ? (
        <div className="pf-preview-banner" role="status">
          Preview of your draft — this page is not public and is marked noindex.
        </div>
      ) : null}
      <script
        type="application/ld+json"
        // JSON-LD built from the owner's own published fields; no user-supplied script.
        dangerouslySetInnerHTML={{ __html: JSON.stringify(structuredData) }}
      />
      {(() => {
        const Template = resolveTemplate(portfolio.templateSlug);
        return <Template portfolio={portfolio} />;
      })()}
    </main>
  );
}
