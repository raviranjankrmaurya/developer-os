'use client';

import { useCallback, useEffect, useState } from 'react';
import { Check, Sparkles, Trash2 } from 'lucide-react';
import { api, ApiError, type Project } from '@/lib/api';
import { Alert, Badge, Button, Card, CardHeader, Field, Select, Spinner } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Suggestion = {
  id: string;
  feature: string;
  targetId: string | null;
  content: string;
  status: string;
  model: string | null;
  createdAt: string;
};

type Usage = { usedToday: number; dailyLimit: number; costMicros: number; configured: boolean };

const FEATURES = [
  { value: 'PROFILE_BIO', label: 'Biography' },
  { value: 'PROFILE_HEADLINE', label: 'Professional headline' },
  { value: 'PROJECT_DESCRIPTION', label: 'Project description' },
];

export default function AiStudioPage() {
  const [feature, setFeature] = useState('PROFILE_BIO');
  const [projects, setProjects] = useState<Project[]>([]);
  const [targetId, setTargetId] = useState('');
  const [suggestions, setSuggestions] = useState<Suggestion[]>([]);
  const [usage, setUsage] = useState<Usage | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [drafts, quota, projectPage] = await Promise.all([
        api<Suggestion[]>('/api/v1/me/ai/suggestions'),
        api<Usage>('/api/v1/me/ai/usage'),
        api<{ content: Project[] }>('/api/v1/me/projects?size=50'),
      ]);
      setSuggestions(drafts);
      setUsage(quota);
      setProjects(projectPage.content ?? []);
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load AI Studio.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const draft = async () => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api('/api/v1/me/ai/suggestions', {
        method: 'POST',
        body: JSON.stringify({
          feature,
          targetId: feature === 'PROJECT_DESCRIPTION' ? targetId || null : null,
        }),
      });
      setNotice('Draft ready below. Nothing has changed yet — accept it to apply.');
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not create a draft.');
    } finally {
      setBusy(false);
    }
  };

  const decide = async (id: string, action: 'accept' | 'discard') => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await api(`/api/v1/me/ai/suggestions/${id}/${action}`, { method: 'POST' });
      setNotice(action === 'accept' ? 'Applied to your content.' : 'Draft discarded.');
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not update the draft.');
    } finally {
      setBusy(false);
    }
  };

  if (loading) return <Spinner label="Loading AI Studio" />;

  const pending = suggestions.filter((s) => s.status === 'PENDING');
  const decided = suggestions.filter((s) => s.status !== 'PENDING');
  const remaining = usage ? Math.max(0, usage.dailyLimit - usage.usedToday) : 0;

  return (
    <>
      <PageHead
        title="AI Studio"
        lede="Drafts are suggestions, not edits. Nothing reaches your portfolio until you accept it."
      />

      <div className="stack">
        {error ? <Alert>{error}</Alert> : null}
        {notice ? <Alert tone="success">{notice}</Alert> : null}
        {usage && !usage.configured ? (
          <Alert tone="info">
            AI is not configured on this server (no provider key). Drafting is disabled until it is.
          </Alert>
        ) : null}

        <Card>
          <CardHeader
            title="Draft content"
            subtitle={usage ? `${remaining} of ${usage.dailyLimit} requests left in the last 24 hours` : undefined}
            action={<Badge tone={remaining > 0 ? 'success' : 'warning'}>{remaining > 0 ? 'Available' : 'Limit reached'}</Badge>}
          />
          <div className="card-body grid-2">
            <Field label="What should I draft?">
              <Select
                value={feature}
                onChange={(e) => setFeature(e.target.value)}
                options={FEATURES}
              />
            </Field>
            {feature === 'PROJECT_DESCRIPTION' ? (
              <Field label="Project" hint="Only your own projects are listed.">
                <Select
                  value={targetId}
                  onChange={(e) => setTargetId(e.target.value)}
                  options={[{ value: '', label: 'Choose a project…' }, ...projects.map((p) => ({ value: p.id ?? '', label: p.title }))]}
                />
              </Field>
            ) : null}
            <div className="row" style={{ gridColumn: '1 / -1' }}>
              <Button onClick={() => void draft()} loading={busy} disabled={remaining === 0 || (feature === 'PROJECT_DESCRIPTION' && !targetId)}>
                <Sparkles size={15} aria-hidden /> Draft with AI
              </Button>
            </div>
          </div>
        </Card>

        <Card>
          <CardHeader title="Waiting for you" subtitle="Accept to apply, discard to throw away." />
          <div className="card-body stack">
            {pending.length === 0 ? (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>No drafts waiting.</p>
            ) : (
              pending.map((suggestion) => (
                <div key={suggestion.id} style={{ border: '1px solid rgb(var(--line))', borderRadius: 12, padding: 16 }}>
                  <div className="row" style={{ justifyContent: 'space-between' }}>
                    <Badge>{suggestion.feature.replace('_', ' ')}</Badge>
                    {suggestion.model ? (
                      <span style={{ fontFamily: 'var(--font-mono)', fontSize: '0.6875rem', color: 'rgb(var(--fg-3))' }}>
                        {suggestion.model}
                      </span>
                    ) : null}
                  </div>
                  <p style={{ marginTop: 12, color: 'rgb(var(--fg-2))', fontSize: '0.9375rem', whiteSpace: 'pre-wrap' }}>
                    {suggestion.content}
                  </p>
                  <div className="row" style={{ marginTop: 12 }}>
                    <Button onClick={() => void decide(suggestion.id, 'accept')} loading={busy}>
                      <Check size={15} aria-hidden /> Accept
                    </Button>
                    <Button variant="danger" onClick={() => void decide(suggestion.id, 'discard')} loading={busy}>
                      <Trash2 size={15} aria-hidden /> Discard
                    </Button>
                  </div>
                </div>
              ))
            )}
          </div>
        </Card>

        {decided.length > 0 ? (
          <Card>
            <CardHeader title="History" subtitle="What you decided, and when." />
            <div className="card-body">
              <table className="table">
                <thead>
                  <tr>
                    <th>Feature</th>
                    <th>Status</th>
                    <th>Draft</th>
                  </tr>
                </thead>
                <tbody>
                  {decided.map((suggestion) => (
                    <tr key={suggestion.id}>
                      <td style={{ fontFamily: 'var(--font-mono)', fontSize: '0.75rem' }}>
                        {suggestion.feature}
                      </td>
                      <td>
                        <Badge tone={suggestion.status === 'ACCEPTED' ? 'success' : 'neutral'}>
                          {suggestion.status}
                        </Badge>
                      </td>
                      <td style={{ color: 'rgb(var(--fg-3))', fontSize: '0.8125rem' }}>
                        {suggestion.content.slice(0, 90)}
                        {suggestion.content.length > 90 ? '…' : ''}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        ) : null}
      </div>
    </>
  );
}
