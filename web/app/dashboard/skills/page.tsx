'use client';

import { type Skill } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Skill>[] = [
  { name: 'name', label: 'Skill', type: 'text', required: true, hint: 'Unique among your own skills.' },
  { name: 'proficiency', label: 'Proficiency (0–100)', type: 'number', min: 0, max: 100 },
  { name: 'description', label: 'Note', type: 'textarea', wide: true },
  { name: 'featured', label: 'Featured', type: 'checkbox', placeholder: 'Highlight on the portfolio' },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function SkillsPage() {
  return (
    <>
      <PageHead
        title="Skills"
        lede="Be honest about proficiency — it is the one number a reader will test in an interview."
      />
      <ListEditor<Skill>
        title="My skills"
        subtitle="Skills without a category are filed under General."
        endpoint="/api/v1/me/skills"
        fields={fields}
        columns={[
          { label: 'Skill', render: (item) => <strong>{item.name}</strong> },
          { label: 'Proficiency', render: (item) => `${item.proficiency}`, className: 'num' },
          { label: 'Featured', render: (item) => (item.featured ? 'Yes' : '—') },
        ]}
        emptyTitle="No skills yet"
        emptyBody="List the languages, frameworks and tools you would defend in a technical interview."
        makeBlank={() => ({ name: '', proficiency: 50, featured: false, displayOrder: 0 })}
        itemLabel={(item) => item.name}
      />
    </>
  );
}
