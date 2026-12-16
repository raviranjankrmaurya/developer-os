'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { useAuth } from '@/lib/auth';
import { ApiError } from '@/lib/api';
import { Alert, Button, Card, Field, TextInput } from '@/components/ui';

export default function LoginPage() {
  const { signIn, user, loading } = useAuth();
  const router = useRouter();

  // Guest-only screen: a signed-in visitor belongs in the dashboard.
  useEffect(() => {
    if (!loading && user) {
      router.replace('/dashboard');
    }
  }, [loading, user, router]);
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await signIn(identifier, password);
      router.push('/dashboard');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not sign in.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="auth-wrap">
      <div className="auth-card">
        <div className="auth-head">
          <h1 className="auth-title">Sign in</h1>
          <p className="auth-sub">Use the email address or username you registered with.</p>
        </div>

        <Card>
          <form className="card-body form-stack" onSubmit={submit}>
            {error ? <Alert>{error}</Alert> : null}
            <Field label="Email or username">
              <TextInput
                value={identifier}
                onChange={(e) => setIdentifier(e.target.value)}
                autoComplete="username"
                required
              />
            </Field>
            <Field label="Password">
              <TextInput
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete="current-password"
                required
              />
            </Field>
            <Button type="submit" loading={busy}>
              Sign in
            </Button>
          </form>
        </Card>

        <p className="auth-foot">
          No account yet? <Link href="/register">Create one</Link>
        </p>
      </div>
    </main>
  );
}
