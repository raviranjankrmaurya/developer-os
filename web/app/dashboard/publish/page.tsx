'use client';

import { useCallback, useEffect, useState } from 'react';
import { ExternalLink, Eye, Rocket, Undo2 } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import type { PublicationStatus } from '@/lib/portfolio';
import { Alert, Badge, Button, Card, CardHeader, Spinner } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

export default function PublishPage() {
  const [status, setStatus] = useState<PublicationStatus | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setStatus(await api<PublicationStatus>('/api/v1/me/portfolio/status'));
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load the publication state.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const publish = async () => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api('/api/v1/me/portfolio/publish', { method: 'POST' });
      setNotice('Published. Your portfolio is live at the address below.');
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not publish.');
    } finally {
      setBusy(false);
    }
  };

  const unpublish = async () => {
    if (!window.confirm('Take your portfolio offline? The page will return 404 until you publish again.')) return;
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api('/api/v1/me/portfolio/unpublish', { method: 'POST' });
      setNotice('Unpublished. The public page now returns not found.');
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not unpublish.');
    } finally {
      setBusy(false);
    }
  };

  const openPreview = async () => {
    setError(null);
    try {
      const result = await api<{ token: string }>('/api/v1/me/portfolio/preview-token');
      const username = status?.publicPath?.replace('/u/', '') ?? '';
      const url = `/u/${username}?preview=${encodeURIComponent(result.token)}`;
      setPreviewUrl(url);
      window.open(url, '_blank', 'noopener');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not create a preview link.');
    }
  };

  if (loading) return <Spinner label="Loading publication state" />;

  const published = status?.status === 'PUBLISHED';

  return (
    <>
      <PageHead
        title="Publishing"
        lede="Publishing takes a snapshot. Editing afterwards changes nothing a visitor can see until you publish again."
      />

      <div className="stack">
        {error ? <Alert>{error}</Alert> : null}
        {notice ? <Alert tone="success">{notice}</Alert> : null}

        <Card>
          <CardHeader
            title="Public portfolio"
            subtitle={published ? 'Live now' : status?.status === 'UNPUBLISHED' ? 'Taken offline' : 'Not published yet'}
            action={
              <Badge tone={published ? 'success' : status?.hasUnpublishedChanges ? 'warning' : 'neutral'}>
                {published ? 'Published' : status?.status === 'UNPUBLISHED' ? 'Unpublished' : 'Draft'}
              </Badge>
            }
          />
          <div className="card-body stack">
            <div className="grid-2">
              <div>
                <p className="field-label">Address</p>
                <p style={{ fontFamily: 'var(--font-mono)', fontSize: '0.875rem' }}>
                  {status?.publicPath ?? '—'}
                </p>
              </div>
              <div>
                <p className="field-label">Version</p>
                <p style={{ fontFamily: 'var(--font-mono)', fontSize: '0.875rem' }}>{status?.version ?? 0}</p>
              </div>
              <div>
                <p className="field-label">Last published</p>
                <p style={{ fontFamily: 'var(--font-mono)', fontSize: '0.875rem' }}>
                  {status?.publishedAt ? new Date(status.publishedAt).toLocaleString() : 'Never'}
                </p>
              </div>
              <div>
                <p className="field-label">Draft changes</p>
                <p style={{ fontSize: '0.875rem' }}>
                  {status?.hasUnpublishedChanges ? 'Yes — publish to make them live' : 'None since the last publish'}
                </p>
              </div>
            </div>

            <div className="row">
              <Button onClick={() => void publish()} loading={busy}>
                <Rocket size={15} aria-hidden /> {published ? 'Publish changes' : 'Publish portfolio'}
              </Button>
              <Button variant="ghost" onClick={() => void openPreview()}>
                <Eye size={15} aria-hidden /> Preview draft
              </Button>
              {published ? (
                <>
                  <a className="btn btn-ghost" href={status?.publicPath} target="_blank" rel="noopener noreferrer">
                    <ExternalLink size={15} aria-hidden /> Open public page
                  </a>
                  <Button variant="danger" onClick={() => void unpublish()}>
                    <Undo2 size={15} aria-hidden /> Unpublish
                  </Button>
                </>
              ) : null}
            </div>

            {previewUrl ? (
              <p className="field-hint">
                Preview link (valid 30 minutes):{' '}
                <span style={{ fontFamily: 'var(--font-mono)' }}>{previewUrl}</span>
              </p>
            ) : null}
          </div>
        </Card>

        <Card>
          <CardHeader title="What publishing includes" subtitle="Only published content is visible." />
          <div className="card-body">
            <ul style={{ margin: 0, paddingLeft: 18, color: 'rgb(var(--fg-2))', fontSize: '0.875rem', display: 'grid', gap: 6 }}>
              <li>Your profile: name, headline, biography, location, contact email and résumé link.</li>
              <li>Social links you marked visible.</li>
              <li>Projects marked PUBLISHED — project drafts stay private.</li>
              <li>Experience, education, skills, achievements and certifications.</li>
            </ul>
          </div>
        </Card>
      </div>
    </>
  );
}
