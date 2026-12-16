'use client';

import Link from 'next/link';
import { useSearchParams } from 'next/navigation';
import { Suspense, useEffect, useState } from 'react';
import { auth as authApi, ApiError } from '@/lib/api';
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
  const [resent, setResent] = useState(false);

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
    try {
      await authApi.resend(email);
      setResent(true);
    } catch {
      setResent(true); // The endpoint answers the same way whether or not the address exists.
    }
  };

  return (
    <main className="auth-wrap">
      <div className="auth-card">
        <div className="auth-head">
          <h1 className="auth-title">
            {state === 'done' ? 'Email verified' : state === 'failed' ? 'Link did not work' : 'Verify your email'}
          </h1>
          <p className="auth-sub">
            {state === 'done'
              ? 'You can sign in now.'
              : 'Open the link we sent to finish setting up your account.'}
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
                <Field label="Email" hint="We will send a new verification link.">
                  <TextInput type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
                </Field>
                <Button type="button" onClick={() => void resend()} disabled={!email}>
                  Resend verification email
                </Button>
                {resent ? <Alert tone="success">If that address needs verification, an email is on its way.</Alert> : null}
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
