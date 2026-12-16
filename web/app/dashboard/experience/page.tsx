'use client';

import { type Experience } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Experience>[] = [
  { name: 'company', label: 'Organisation', type: 'text', required: true },
  { name: 'role', label: 'Role', type: 'text', required: true },
  {
    name: 'employmentType',
    label: 'Employment type',
    type: 'select',
    options: [
      { value: 'FULL_TIME', label: 'Full time' },
      { value: 'INTERNSHIP', label: 'Internship' },
      { value: 'PART_TIME', label: 'Part time' },
      { value: 'CONTRACT', label: 'Contract' },
      { value: 'FREELANCE', label: 'Freelance' },
    ],
  },
  { name: 'location', label: 'Location', type: 'text' },
  { name: 'startDate', label: 'Start date', type: 'date', required: true },
  { name: 'endDate', label: 'End date', type: 'date', hint: 'Leave empty while this is your current role.' },
  { name: 'current', label: 'Current role', type: 'checkbox' },
  { name: 'technologies', label: 'Technologies', type: 'text', hint: 'Comma separated.' },
  { name: 'description', label: 'Description', type: 'textarea', wide: true },
  { name: 'responsibilities', label: 'Responsibilities', type: 'textarea', wide: true },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function ExperiencePage() {
  return (
    <>
      <PageHead title="Experience" lede="Roles, newest first. Say what you built, not what the team was called." />
      <ListEditor<Experience>
        title="My experience"
        subtitle="Only visible on your portfolio once publishing ships."
        endpoint="/api/v1/me/experiences"
        fields={fields}
        columns={[
          { label: 'Role', render: (item) => <strong>{item.role}</strong> },
          { label: 'Organisation', render: (item) => item.company },
          {
            label: 'Period',
            render: (item) => (
              <span style={{ fontFamily: 'var(--font-mono)', fontSize: '0.8125rem' }}>
                {item.startDate} → {item.current ? 'present' : item.endDate ?? '—'}
              </span>
            ),
          },
        ]}
        emptyTitle="No experience yet"
        emptyBody="Internships, freelance work and open-source contributions all count."
        makeBlank={() => ({
          company: '',
          role: '',
          employmentType: 'FULL_TIME',
          current: false,
          displayOrder: 0,
        })}
        itemLabel={(item) => `${item.role} at ${item.company}`}
      />
    </>
  );
}
