import type { Metadata } from 'next';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'Features — Developer.OS',
  description:
    'Profile, projects, experience, education, skills, achievements, certifications, writing, research, lab notes and open-source stories — all in one workspace, all private to you.',
  alternates: { canonical: '/features' },
};

const GROUPS = [
  {
    title: 'Your profile',
    body: 'Headline, biography, location, availability, photo and social links. One identity used by every template.',
    items: ['Profile photo upload', 'Social links, ordered', 'Availability flag'],
  },
  {
    title: 'Your work',
    body: 'Projects with a summary, a full description, repository and live links. Drafts stay drafts until you publish the portfolio.',
    items: ['Project drafts', 'Repository and demo links', 'Category and ordering'],
  },
  {
    title: 'Your history',
    body: 'Experience, education, skills, achievements and certifications, each with its own editor and validation.',
    items: ['Roles with date ranges', 'Degrees and grades', 'Skills with proficiency'],
  },
  {
    title: 'Your writing',
    body: 'Articles, research papers, engineering lab notes and contribution stories — the sections most portfolios leave out.',
    items: ['Articles with status', 'Papers with abstract and DOI', 'Contribution stories'],
  },
  {
    title: 'Publishing',
    body: 'Preview the exact page a visitor will see, publish it to /u/your-username, and unpublish whenever you want.',
    items: ['Snapshot publishing', 'Signed preview links', 'Instant unpublish'],
  },
  {
    title: 'AI Studio',
    body: 'Draft a biography, a headline or a project description from your own content. Every draft needs your approval.',
    items: ['Drafts, never edits', 'Daily quota', 'Accept or discard'],
  },
];

export default function FeaturesPage() {
  return (
    <MarketingPage
      eyebrow="Features"
      title="A workspace for the whole of your professional identity"
      lede="Nothing here is a mock-up: each section is an editor you can use the moment you sign in."
    >
      <div className="grid-3">
        {GROUPS.map((group) => (
          <section key={group.title} className="panel">
            <h2>{group.title}</h2>
            <p>{group.body}</p>
            <ul className="tick-list">
              {group.items.map((item) => (
                <li key={item}>{item}</li>
              ))}
            </ul>
          </section>
        ))}
      </div>
    </MarketingPage>
  );
}
