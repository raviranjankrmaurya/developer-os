'use client';

import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { Badge } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Experiment = {
  id?: string;
  title: string;
  slug: string;
  objective: string;
  description: string;
  technologies: string;
  status: string;
  progress: number;
  results: string;
  githubUrl: string;
};

const fields: FieldDef<Experiment>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'slug', label: 'Slug', type: 'text' },
  { name: 'objective', label: 'Objective', type: 'textarea', required: true, wide: true },
  { name: 'description', label: 'Description', type: 'textarea', required: true, wide: true },
  { name: 'technologies', label: 'Technologies', type: 'text' },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    options: [
      { value: 'ACTIVE', label: 'Active' },
      { value: 'COMPLETED', label: 'Completed' },
      { value: 'SHELVED', label: 'Shelved' },
    ],
  },
  { name: 'progress', label: 'Progress (%)', type: 'number', min: 0, max: 100 },
  { name: 'results', label: 'Results', type: 'textarea', wide: true },
  { name: 'githubUrl', label: 'Repository URL', type: 'text', wide: true },
];

export default function LabPage() {
  return (
    <>
      <PageHead title="Engineering lab" lede="Experiments in progress and what they found." />
      <ListEditor<Experiment>
        title="Experiments"
        subtitle="Objective and description are required."
        endpoint="/api/v1/me/lab"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => item.title },
          { label: 'Status', render: (item) => <Badge tone={item.status === 'ACTIVE' ? 'success' : 'neutral'}>{item.status}</Badge> },
          { label: 'Progress', render: (item) => `${item.progress}%`, className: 'num' },
        ]}
        emptyTitle="No experiments yet"
        emptyBody="Add what you are trying, why, and what it showed."
        makeBlank={() => ({ title: '', slug: '', objective: '', description: '', technologies: '', status: 'ACTIVE', progress: 0, results: '', githubUrl: '' })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
