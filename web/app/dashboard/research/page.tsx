'use client';

import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { Badge } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Research = {
  id?: string;
  title: string;
  slug: string;
  abstractText: string;
  authors: string;
  status: string;
  publication: string;
  doi: string;
  pdfUrl: string;
};

const fields: FieldDef<Research>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'slug', label: 'Slug', type: 'text' },
  { name: 'abstractText', label: 'Abstract', type: 'textarea', required: true, wide: true },
  { name: 'authors', label: 'Authors', type: 'text', required: true },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    options: [
      { value: 'IN_PROGRESS', label: 'In progress' },
      { value: 'SUBMITTED', label: 'Submitted' },
      { value: 'PUBLISHED', label: 'Published' },
      { value: 'ARCHIVED', label: 'Archived' },
    ],
  },
  { name: 'publication', label: 'Publication', type: 'text' },
  { name: 'doi', label: 'DOI', type: 'text' },
  { name: 'pdfUrl', label: 'PDF URL', type: 'text', wide: true },
];

export default function ResearchPage() {
  return (
    <>
      <PageHead title="Research papers" lede="Papers and preprints. Only you can edit them." />
      <ListEditor<Research>
        title="Papers"
        subtitle="Title, abstract and authors are required."
        endpoint="/api/v1/me/research"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => item.title },
          { label: 'Authors', render: (item) => item.authors },
          { label: 'Status', render: (item) => <Badge tone={item.status === 'PUBLISHED' ? 'success' : 'neutral'}>{item.status}</Badge> },
        ]}
        emptyTitle="No papers yet"
        emptyBody="Add a paper with its abstract and authors."
        makeBlank={() => ({ title: '', slug: '', abstractText: '', authors: '', status: 'IN_PROGRESS', publication: '', doi: '', pdfUrl: '' })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
