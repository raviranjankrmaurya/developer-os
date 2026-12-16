'use client';

import { type Education } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Education>[] = [
  { name: 'institution', label: 'Institution', type: 'text', required: true },
  { name: 'degree', label: 'Degree', type: 'text', required: true },
  { name: 'field', label: 'Field of study', type: 'text', required: true },
  { name: 'startDate', label: 'Start date', type: 'date', required: true },
  { name: 'endDate', label: 'End date', type: 'date' },
  { name: 'grade', label: 'Grade', type: 'text' },
  { name: 'description', label: 'Description', type: 'textarea', wide: true },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function EducationPage() {
  return (
    <>
      <PageHead title="Education" lede="Degrees and formal programmes, most recent first." />
      <ListEditor<Education>
        title="My education"
        subtitle="Only visible on your portfolio once publishing ships."
        endpoint="/api/v1/me/education"
        fields={fields}
        columns={[
          { label: 'Degree', render: (item) => <strong>{item.degree}</strong> },
          { label: 'Institution', render: (item) => item.institution },
          { label: 'Field', render: (item) => item.field },
          {
            label: 'Period',
            render: (item) => (
              <span style={{ fontFamily: 'var(--font-mono)', fontSize: '0.8125rem' }}>
                {item.startDate} → {item.endDate ?? 'present'}
              </span>
            ),
          },
        ]}
        emptyTitle="No education entries"
        emptyBody="Add the programme you are studying or have completed."
        makeBlank={() => ({ institution: '', degree: '', field: '', displayOrder: 0 })}
        itemLabel={(item) => `${item.degree} at ${item.institution}`}
      />
    </>
  );
}
