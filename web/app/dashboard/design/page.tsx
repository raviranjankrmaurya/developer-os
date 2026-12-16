'use client';

import { useCallback, useEffect, useState } from 'react';
import { Check } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { Alert, Badge, Button, Card, CardHeader, Spinner } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Template = {
  slug: string;
  name: string;
  description: string | null;
  category: string | null;
  priceCents: number;
  version: number;
};

export default function DesignPage() {
  const [templates, setTemplates] = useState<Template[]>([]);
  const [current, setCurrent] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [available, mine] = await Promise.all([
        api<Template[]>('/api/public/templates'),
        api<{ slug: string }>('/api/v1/me/template'),
      ]);
      setTemplates(available);
      setCurrent(mine.slug);
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load the templates.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const choose = async (slug: string) => {
    setBusy(slug);
    setError(null);
    setNotice(null);
    try {
      await api('/api/v1/me/template', { method: 'PUT', body: JSON.stringify({ slug }) });
      setCurrent(slug);
      setNotice('Template selected. Publish your portfolio to make it live.');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not change the template.');
    } finally {
      setBusy(null);
    }
  };

  if (loading) return <Spinner label="Loading templates" />;

  return (
    <>
      <PageHead
        title="Design"
        lede="Every template renders the same content. Switching never moves or deletes anything you have written."
      />

      <div className="stack">
        {error ? <Alert>{error}</Alert> : null}
        {notice ? <Alert tone="success">{notice}</Alert> : null}

        {templates.map((template) => {
          const active = template.slug === current;
          return (
            <Card key={template.slug}>
              <CardHeader
                title={template.name}
                subtitle={template.description ?? undefined}
                action={
                  active ? (
                    <Badge tone="success">In use</Badge>
                  ) : (
                    <Button onClick={() => void choose(template.slug)} loading={busy === template.slug}>
                      <Check size={15} aria-hidden /> Use this template
                    </Button>
                  )
                }
              />
              <div className="card-body row" style={{ color: 'rgb(var(--fg-3))', fontSize: '0.8125rem' }}>
                <span style={{ fontFamily: 'var(--font-mono)' }}>{template.slug}</span>
                {template.category ? <span>· {template.category}</span> : null}
                <span>· v{template.version}</span>
                <span>· {template.priceCents === 0 ? 'Free' : `₹${template.priceCents / 100}`}</span>
              </div>
            </Card>
          );
        })}

        <Card>
          <CardHeader title="How templates work" subtitle="Presentation only." />
          <div className="card-body">
            <ul style={{ margin: 0, paddingLeft: 18, color: 'rgb(var(--fg-2))', fontSize: '0.875rem', display: 'grid', gap: 6 }}>
              <li>A template is a component that ships with the application, not code you upload.</li>
              <li>Switching changes how your content is presented; the content itself is untouched.</li>
              <li>Your published page keeps the template it was published with until you publish again.</li>
            </ul>
          </div>
        </Card>
      </div>
    </>
  );
}
