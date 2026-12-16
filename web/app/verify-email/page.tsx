'use client';

import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { Suspense, useEffect, useState } from 'react';
import { api, auth as authApi, ApiError } from '@/lib/api';
import { Alert, Button, Card, Field, TextInput } from '@/components/ui';

function VerifyEmailInner() {
  const params = useSearchParams();
  const token = params.get('token');
  const emailParam = params.get('email') ?? '';

  const [state, setState] = useState<'idle' | 'working' | 'done' | 'failed'>(
    token ? 'working' : 'idle',
  );
  const [message, setMessage] = useState<string | null>(null);
  const [email, setEmail] = useState(emailParam);
  const [code, setCode] = useState('');
  const [resent, setResent] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!token) return;
    (async () => {
      try {
        await authApi.verifyEmail(token);
        setState('done');
      } catch (e) {
        setMessage(e instanceof ApiError ? e.message : 'This verification link did not work.');
        setState('failed');
      }
    })();
  }, [token]);

  const resend = async () => {
    setBusy(true);
    setMessage(null);
    try {
      // The server returns the code only when it is configured to expose it, which is how the
      // flow works while no mail provider is connected. Otherwise it is in the e-mail.
      const result = await api<{ sent: boolean; code?: string }>('/api/v1/account/resend-verification', {
        method: 'POST',
        body: JSON.stringify({ email }),
      });
      if (result.code) setCode(result.code);
      setResent(true);
    } catch {
      setResent(true); // The endpoint answers the same way whether or not the address exists.
    } finally {
      setBusy(false);
    }
  };

  const verify = async () => {
    setBusy(true);
    setMessage(null);
    try {
      await api('/api/v1/account/verify-email-code', {
        method: 'POST',
        body: JSON.stringify({ email, code }),
      });
      setState('done');
    } catch (e) {
      setMessage(e instanceof ApiError ? e.message : 'That code did not work.');
      setState('failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="auth-wrap">
      <div className="auth-card">
        <div className="auth-head">
          <h1 className="auth-title">
            {state === 'done' ? 'Email verified' : state === 'failed' ? 'Code did not work' : 'Verify your email'}
          </h1>
          <p className="auth-sub">
            {state === 'done'
              ? 'You can sign in now.'
              : 'Enter the six-digit code from the e-mail, or open the link in it.'}
          </p>
        </div>

        <Card>
          <div className="card-body form-stack">
            {state === 'working' ? <Alert tone="info">Verifying your link…</Alert> : null}
            {state === 'failed' && message ? <Alert>{message}</Alert> : null}

            {state === 'done' ? (
              <Link className="btn btn-primary" href="/login">
                Go to sign in
              </Link>
            ) : (
              <>
                <Field label="Email" hint="Use the address you registered with.">
                  <TextInput type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
                </Field>

                <Field label="Six-digit code" hint="Valid for 24 hours.">
                  <TextInput
                    value={code}
                    onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    placeholder="000000"
                    style={{ fontFamily: 'var(--font-mono)', letterSpacing: '0.35em', fontSize: '1.125rem' }}
                  />
                </Field>

                <Button type="button" onClick={() => void verify()} loading={busy} disabled={!email || code.length !== 6}>
                  Verify account
                </Button>

                <Button type="button" variant="ghost" onClick={() => void resend()} loading={busy} disabled={!email}>
                  Send a new code
                </Button>

                {resent ? (
                  <Alert tone="success">
                    If that address needs verification, a code is on its way.
                  </Alert>
                ) : null}
              </>
            )}
          </div>
        </Card>

        <p className="auth-foot">
          <Link href="/login">Back to sign in</Link>
        </p>
      </div>
    </main>
  );
}

export default function VerifyEmailPage() {
  return (
    <Suspense fallback={<main className="auth-wrap">Loading…</main>}>
      <VerifyEmailInner />
    </Suspense>
  );
}
