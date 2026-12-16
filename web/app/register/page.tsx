'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { useState } from 'react';
import { auth as authApi, ApiError } from '@/lib/api';
import { useAuth } from '@/lib/auth';
import { Alert, Button, Card, Field, TextInput } from '@/components/ui';

export default function RegisterPage() {
  const router = useRouter();
  const { user, loading } = useAuth();

  // Guest-only screen: a signed-in visitor belongs in the dashboard.
  useEffect(() => {
    if (!loading && user) {
      router.replace('/dashboard');
    }
  }, [loading, user, router]);
  const [form, setForm] = useState({ email: '', username: '', password: '', displayName: '' });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const update = (key: keyof typeof form) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setForm((current) => ({ ...current, [key]: event.target.value }));

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await authApi.register({
        email: form.email,
        username: form.username,
        password: form.password,
        displayName: form.displayName || undefined,
      });
      router.push(`/verify-email?email=${encodeURIComponent(form.email)}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not create the account.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <main className="auth-wrap">
      <div className="auth-card">
        <div className="auth-head">
          <h1 className="auth-title">Create your account</h1>
          <p className="auth-sub">Your username becomes your public address once publishing ships.</p>
        </div>

        <Card>
          <form className="card-body form-stack" onSubmit={submit}>
            {error ? <Alert>{error}</Alert> : null}
            <Field label="Email" hint="Used to verify your account and recover access.">
              <TextInput type="email" value={form.email} onChange={update('email')} autoComplete="email" required />
            </Field>
            <Field label="Username" hint="3–40 characters: letters, digits and hyphens.">
              <TextInput value={form.username} onChange={update('username')} autoComplete="username" required />
            </Field>
            <Field label="Display name">
              <TextInput value={form.displayName} onChange={update('displayName')} autoComplete="name" />
            </Field>
            <Field label="Password" hint="At least 10 characters.">
              <TextInput
                type="password"
                value={form.password}
                onChange={update('password')}
                autoComplete="new-password"
                minLength={10}
                required
              />
            </Field>
            <Button type="submit" loading={busy}>
              Create account
            </Button>
          </form>
        </Card>

        <p className="auth-foot">
          Already registered? <Link href="/login">Sign in</Link>
        </p>
      </div>
    </main>
  );
}
