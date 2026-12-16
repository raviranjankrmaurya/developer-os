'use client';

import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { Badge } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Article = {
  id?: string;
  title: string;
  slug: string;
  summary: string;
  content: string;
  coverImageUrl: string;
  status: string;
  seoTitle: string;
  seoDescription: string;
  readingTimeMinutes: number;
};

const fields: FieldDef<Article>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'slug', label: 'Slug', type: 'text', hint: 'Leave blank and it is built from the title.' },
  { name: 'summary', label: 'Summary', type: 'textarea', wide: true },
  { name: 'content', label: 'Content', type: 'textarea', required: true, wide: true },
  { name: 'coverImageUrl', label: 'Cover image URL', type: 'text', wide: true },
  {
    name: 'status',
    label: 'Status',
    type: 'select',
    options: [
      { value: 'DRAFT', label: 'Draft' },
      { value: 'PUBLISHED', label: 'Published' },
      { value: 'ARCHIVED', label: 'Archived' },
    ],
  },
  { name: 'readingTimeMinutes', label: 'Reading time (min)', type: 'number', min: 1 },
  { name: 'seoTitle', label: 'SEO title', type: 'text' },
  { name: 'seoDescription', label: 'SEO description', type: 'text', wide: true },
];

export default function ArticlesPage() {
  return (
    <>
      <PageHead title="Technical writing" lede="Articles you have written. Only you can edit them." />
      <ListEditor<Article>
        title="Articles"
        subtitle="Drafts stay private until you publish them."
        endpoint="/api/v1/me/articles"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => item.title },
          { label: 'Status', render: (item) => <Badge tone={item.status === 'PUBLISHED' ? 'success' : 'neutral'}>{item.status}</Badge> },
          { label: 'Reading', render: (item) => `${item.readingTimeMinutes} min`, className: 'num' },
        ]}
        emptyTitle="No articles yet"
        emptyBody="Write your first article — it stays a draft until you publish it."
        makeBlank={() => ({ title: '', slug: '', summary: '', content: '', coverImageUrl: '', status: 'DRAFT', seoTitle: '', seoDescription: '', readingTimeMinutes: 5 })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
