'use client';

import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

type Story = {
  id?: string;
  title: string;
  repository: string;
  problem: string;
  whatIContributed: string;
  whyIContributed: string;
  whatILearned: string;
  impact: string;
  technologies: string;
};

const fields: FieldDef<Story>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'repository', label: 'Repository', type: 'text', required: true },
  { name: 'problem', label: 'The problem', type: 'textarea', required: true, wide: true },
  { name: 'whatIContributed', label: 'What you contributed', type: 'textarea', required: true, wide: true },
  { name: 'whyIContributed', label: 'Why', type: 'textarea', wide: true },
  { name: 'whatILearned', label: 'What you learned', type: 'textarea', wide: true },
  { name: 'impact', label: 'Impact', type: 'textarea', wide: true },
  { name: 'technologies', label: 'Technologies', type: 'text', wide: true },
];

export default function StoriesPage() {
  return (
    <>
      <PageHead title="Contribution stories" lede="Open-source work, written as a story rather than a link." />
      <ListEditor<Story>
        title="Stories"
        subtitle="Title, repository, problem and contribution are required."
        endpoint="/api/v1/me/stories"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => item.title },
          { label: 'Repository', render: (item) => <span style={{ fontFamily: 'var(--font-mono)', fontSize: '0.8125rem' }}>{item.repository}</span> },
        ]}
        emptyTitle="No stories yet"
        emptyBody="Add a contribution with the problem it solved and what you learned."
        makeBlank={() => ({ title: '', repository: '', problem: '', whatIContributed: '', whyIContributed: '', whatILearned: '', impact: '', technologies: '' })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
