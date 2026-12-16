'use client';

import { type Certification } from '@/lib/api';
import { ListEditor, type FieldDef } from '@/components/ListEditor';
import { PageHead } from '@/components/AppShell';

const fields: FieldDef<Certification>[] = [
  { name: 'title', label: 'Title', type: 'text', required: true },
  { name: 'issuer', label: 'Issuer', type: 'text', required: true },
  { name: 'issueDate', label: 'Issue date', type: 'date', required: true },
  { name: 'expiryDate', label: 'Expiry date', type: 'date' },
  { name: 'credentialId', label: 'Credential ID', type: 'text' },
  { name: 'credentialUrl', label: 'Credential URL', type: 'text', placeholder: 'https://' },
  { name: 'featured', label: 'Featured', type: 'checkbox' },
  { name: 'displayOrder', label: 'Display order', type: 'number', min: 0 },
];

export default function CertificationsPage() {
  return (
    <>
      <PageHead title="Certifications" lede="Verifiable credentials, with the link a reader can check." />
      <ListEditor<Certification>
        title="My certifications"
        subtitle="Only visible on your portfolio once publishing ships."
        endpoint="/api/v1/me/certifications"
        fields={fields}
        columns={[
          { label: 'Title', render: (item) => <strong>{item.title}</strong> },
          { label: 'Issuer', render: (item) => item.issuer },
          { label: 'Issued', render: (item) => <span style={{ fontFamily: 'var(--font-mono)' }}>{item.issueDate}</span> },
        ]}
        emptyTitle="No certifications yet"
        emptyBody="Cloud, security and language certifications are worth listing when the issuer is recognisable."
        makeBlank={() => ({ title: '', issuer: '', issueDate: '', featured: false, displayOrder: 0 })}
        itemLabel={(item) => item.title}
      />
    </>
  );
}
