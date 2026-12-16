'use client';

import { useRouter, useSearchParams } from 'next/navigation';
import { Suspense, useState } from 'react';
import { api, ApiError } from '@/lib/api';
import { Alert, Button, Card } from '@/components/ui';

function SandboxCheckout() {
  const params = useSearchParams();
  const router = useRouter();
  const ref = params.get('ref') ?? '';
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const confirm = async () => {
    setBusy(true);
    setError(null);
    try {
      await api(`/api/v1/me/billing/sandbox/confirm/${encodeURIComponent(ref)}`, { method: 'POST' });
      router.push('/dashboard/billing');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not confirm the sandbox payment.');
      setBusy(false);
    }
  };

  return (
    <main className="auth-wrap">
      <div className="auth-card">
        <div className="auth-head">
          <h1 className="auth-title">Sandbox checkout</h1>
          <p className="auth-sub">
            No money moves here. A real provider would take the payment and call back with a signed
            webhook; this page simulates that callback so the flow can be tested end to end.
          </p>
        </div>

        <Card>
          <div className="card-body form-stack">
            {error ? <Alert>{error}</Alert> : null}
            <p className="field-hint" style={{ fontFamily: 'var(--font-mono)' }}>
              reference: {ref || 'missing'}
            </p>
            <Button onClick={() => void confirm()} loading={busy} disabled={!ref}>
              Confirm sandbox payment
            </Button>
            <a className="btn btn-ghost" href="/dashboard/billing">
              Back to billing
            </a>
          </div>
        </Card>
      </div>
    </main>
  );
}

export default function SandboxCheckoutPage() {
  return (
    <Suspense fallback={<main className="auth-wrap">Loading…</main>}>
      <SandboxCheckout />
    </Suspense>
  );
}
