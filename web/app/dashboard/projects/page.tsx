'use client';

import { api, type Project } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { Badge } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Project>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'category', label: 'Category', type: 'text', placeholder: 'FULL_STACK' },
  { name: 'shortSummary', label: 'Short summary', type: 'textarea', required: true, wide: true },
  { name: 'fullDescription', label: 'Full description', type: 'textarea', required: true, wide: true },
  { name: 'liveDemoUrl', label: 'Live demo URL', type: 'text', placeholder: 'https://' },
  { name: 'githubRepoUrl', label: 'Repository URL', type: 'text', placeholder: 'https://github.com/…' },
  { name: 'featured', label: 'Featured', type: 'checkbox', placeholder: 'Show first on the portfolio' },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function ProjectsPage() {
  return (
    <>
      <PageHead
        title="Projects"
        lede="Everything here stays a draft. Publishing arrives with the portfolio engine, so nothing you write appears publicly yet."
      />
      <ListEditor<Project>
        title="My projects"
        subtitle="Drafts only — a project cannot be published until the public portfolio engine exists."
        endpoint="/api/v1/me/projects"
        fields={fields}
        unwrap={(data) => (data as { content?: Project[] }).content ?? []}
        columns={[
          { label: 'Title', render: (item) => <strong>{item.title}</strong> },
          { label: 'Summary', render: (item) => <span style={{ color: 'rgb(var(--fg-3))' }}>{item.shortSummary}</span> },
          { label: 'Status', render: (item) => <Badge tone="warning">{item.status ?? 'DRAFT'}</Badge> },
          { label: 'Order', render: (item) => item.displayOrder ?? 0, className: 'num' },
        ]}
        emptyTitle="No projects yet"
        emptyBody="Add the work you want a recruiter to see first. Two strong projects beat six half-finished ones."
        makeBlank={() => ({ title: '', shortSummary: '', fullDescription: '', category: 'FULL_STACK', featured: false, displayOrder: 0 })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
