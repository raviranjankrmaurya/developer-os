import type { Metadata } from 'next';
import Link from 'next/link';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'Templates — Developer.OS',
  description:
    'Two portfolio templates ship today: Reference, a dense technical layout, and Editorial, a print-inspired serif design. More are being built.',
  alternates: { canonical: '/templates' },
};

const TEMPLATES = [
  {
    slug: 'reference',
    name: 'Reference',
    kind: 'Free',
    body: 'The original Developer.OS portfolio. Dark ink canvas, one accent colour, dense technical typography and cards for each section.',
    notes: ['Best for backend and platform engineers', 'Card-based sections', 'Dark canvas'],
  },
  {
    slug: 'editorial',
    name: 'Editorial',
    kind: 'Free',
    body: 'A print-inspired layout: serif display type, hairline rules, a numbered section index and a two-column reading rhythm.',
    notes: ['Best for writers and researchers', 'No cards at all', 'Warm near-black canvas'],
  },
];

export default function TemplatesPage() {
  return (
    <MarketingPage
      eyebrow="Templates"
      title="Two templates, honestly counted"
      lede="A template changes presentation only. Switching never moves or deletes anything you have written, and a published page keeps the template it was published with."
    >
      <div className="grid-2">
        {TEMPLATES.map((template) => (
          <section key={template.slug} className="panel">
            <div className="panel-head">
              <h2>{template.name}</h2>
              <span className="badge badge-success">{template.kind}</span>
            </div>
            <p>{template.body}</p>
            <ul className="tick-list">
              {template.notes.map((note) => (
                <li key={note}>{note}</li>
              ))}
            </ul>
            <p className="mono-note">template: {template.slug}</p>
          </section>
        ))}
      </div>

      <p className="callout">
        More templates are in development. This page will list them when they actually ship — no
        placeholder grids of designs that do not exist yet. You can{' '}
        <Link href="/register">create an account</Link> and choose either template today.
      </p>
    </MarketingPage>
  );
}
