'use client';

import { type Achievement } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Achievement>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'organization', label: 'Issuer', type: 'text', required: true },
  { name: 'category', label: 'Category', type: 'text', placeholder: 'COMPETITIVE_PROGRAMMING' },
  { name: 'date', label: 'Date', type: 'date', required: true },
  { name: 'proofUrl', label: 'Proof URL', type: 'text', placeholder: 'https://' },
  { name: 'description', label: 'Description', type: 'textarea', wide: true },
  { name: 'featured', label: 'Featured', type: 'checkbox' },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function AchievementsPage() {
  return (
    <>
      <PageHead title="Achievements" lede="Awards, ranks and results — with a link that proves each one." />
      <ListEditor<Achievement>
        title="My achievements"
        subtitle="Only visible on your portfolio once publishing ships."
        endpoint="/api/v1/me/achievements"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => <strong>{item.title}</strong> },
          { label: 'Issuer', render: (item) => item.organization },
          { label: 'Date', render: (item) => <span style={{ fontFamily: 'var(--font-mono)' }}>{item.date}</span> },
        ]}
        emptyTitle="No achievements yet"
        emptyBody="A contest rank or a shipped feature with real users is worth listing."
        makeBlank={() => ({ title: '', organization: '', date: '', featured: false, displayOrder: 0 })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
