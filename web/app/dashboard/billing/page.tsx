'use client';

import { useCallback, useEffect, useState } from 'react';
import { CreditCard, ExternalLink } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { Alert, Badge, Button, Card, CardHeader, Spinner } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Plan = { code: string; name: string; description: string | null; priceCents: number; interval: string; periodDays: number };

type Overview = {
  subscription: { planCode: string | null; status: string; currentPeriodEnd: string; cancelAtPeriodEnd: boolean } | null;
  purchases: { templateSlug: string | null; purchasedAt: string }[];
  entitlements: { templateSlug: string | null; source: string; expiresAt: string | null; active: boolean }[];
  transactions: { providerRef: string; kind: string; status: string; amountCents: number; currency: string; createdAt: string }[];
};

function money(cents: number, currency = 'INR') {
  return new Intl.NumberFormat('en-IN', { style: 'currency', currency, maximumFractionDigits: 0 }).format(cents / 100);
}

export default function BillingPage() {
  const [plans, setPlans] = useState<Plan[]>([]);
  const [overview, setOverview] = useState<Overview | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [availablePlans, mine] = await Promise.all([
        api<Plan[]>('/api/public/billing/plans'),
        api<Overview>('/api/v1/me/billing'),
      ]);
      setPlans(availablePlans);
      setOverview(mine);
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load billing.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const subscribe = async (planCode: string) => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const checkout = await api<{ redirectUrl: string }>('/api/v1/me/billing/subscription/checkout', {
        method: 'POST',
        body: JSON.stringify({ planCode }),
      });
      window.location.href = checkout.redirectUrl;
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not start the checkout.');
      setBusy(false);
    }
  };

  const cancel = async () => {
    if (!window.confirm('Cancel at the end of the paid period? You keep access until then.')) return;
    setBusy(true);
    setError(null);
    try {
      await api('/api/v1/me/billing/subscription/cancel', { method: 'POST' });
      setNotice('Cancelled. Access continues until the end of the current period.');
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not cancel.');
    } finally {
      setBusy(false);
    }
  };

  if (loading) return <Spinner label="Loading billing" />;

  const subscription = overview?.subscription ?? null;
  const live = subscription?.status === 'ACTIVE';

  return (
    <>
      <PageHead
        title="Billing"
        lede="One-time purchases are permanent. A subscription covers every paid template while it is active."
      />

      <div className="stack">
        {error ? <Alert>{error}</Alert> : null}
        {notice ? <Alert tone="success">{notice}</Alert> : null}
        <Alert tone="info">
          Payments run against the sandbox provider: nothing is charged, and the checkout page explains
          what a real provider would do at that step.
        </Alert>

        <Card>
          <CardHeader
            title="Subscription"
            subtitle={subscription ? `${subscription.status}${subscription.cancelAtPeriodEnd ? ' · ends at period end' : ''}` : 'No subscription'}
            action={<Badge tone={live ? 'success' : 'neutral'}>{live ? 'Active' : 'Inactive'}</Badge>}
          />
          <div className="card-body stack">
            {subscription ? (
              <div className="grid-2">
                <div>
                  <p className="field-label">Plan</p>
                  <p style={{ fontFamily: 'var(--font-mono)', fontSize: '0.875rem' }}>{subscription.planCode ?? '—'}</p>
                </div>
                <div>
                  <p className="field-label">Renews / ends</p>
                  <p style={{ fontFamily: 'var(--font-mono)', fontSize: '0.875rem' }}>
                    {new Date(subscription.currentPeriodEnd).toLocaleDateString()}
                  </p>
                </div>
              </div>
            ) : (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>
                No subscription yet. One-time purchases work without one.
              </p>
            )}

            <div className="row">
              {plans.map((plan) => (
                <Button key={plan.code} onClick={() => void subscribe(plan.code)} loading={busy}>
                  <CreditCard size={15} aria-hidden /> {live ? 'Switch to' : 'Subscribe to'} {plan.name} —{' '}
                  {money(plan.priceCents)}/{plan.interval.toLowerCase()}
                </Button>
              ))}
              {live && !subscription?.cancelAtPeriodEnd ? (
                <Button variant="danger" onClick={() => void cancel()} loading={busy}>
                  Cancel subscription
                </Button>
              ) : null}
            </div>
          </div>
        </Card>

        <Card>
          <CardHeader title="Templates you own" subtitle="A purchase never expires." />
          <div className="card-body">
            {overview && overview.purchases.length > 0 ? (
              <ul style={{ margin: 0, paddingLeft: 18, color: 'rgb(var(--fg-2))', fontSize: '0.875rem', display: 'grid', gap: 6 }}>
                {overview.purchases.map((purchase) => (
                  <li key={`${purchase.templateSlug}-${purchase.purchasedAt}`}>
                    <span style={{ fontFamily: 'var(--font-mono)' }}>{purchase.templateSlug}</span> — bought{' '}
                    {new Date(purchase.purchasedAt).toLocaleDateString()}
                  </li>
                ))}
              </ul>
            ) : (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>No purchases yet.</p>
            )}
          </div>
        </Card>

        <Card>
          <CardHeader title="Access" subtitle="What your account can use right now." />
          <div className="card-body">
            {overview && overview.entitlements.length > 0 ? (
              <table className="table">
                <thead>
                  <tr>
                    <th>Template</th>
                    <th>Source</th>
                    <th>Expires</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {overview.entitlements.map((entitlement, index) => (
                    <tr key={`${entitlement.templateSlug}-${entitlement.source}-${index}`}>
                      <td style={{ fontFamily: 'var(--font-mono)' }}>{entitlement.templateSlug}</td>
                      <td>{entitlement.source}</td>
                      <td>{entitlement.expiresAt ? new Date(entitlement.expiresAt).toLocaleDateString() : 'Never'}</td>
                      <td>
                        <Badge tone={entitlement.active ? 'success' : 'neutral'}>
                          {entitlement.active ? 'Active' : 'Expired'}
                        </Badge>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>
                No entitlements. Free templates need none.
              </p>
            )}
          </div>
        </Card>

        <Card>
          <CardHeader title="Transactions" subtitle="Only a verified webhook marks a payment as paid." />
          <div className="card-body">
            {overview && overview.transactions.length > 0 ? (
              <table className="table">
                <thead>
                  <tr>
                    <th>Reference</th>
                    <th>Kind</th>
                    <th className="num">Amount</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {overview.transactions.map((transaction) => (
                    <tr key={transaction.providerRef}>
                      <td style={{ fontFamily: 'var(--font-mono)', fontSize: '0.75rem' }}>{transaction.providerRef}</td>
                      <td>{transaction.kind}</td>
                      <td className="num">{money(transaction.amountCents, transaction.currency)}</td>
                      <td>
                        <Badge tone={transaction.status === 'PAID' ? 'success' : transaction.status === 'FAILED' ? 'danger' : 'warning'}>
                          {transaction.status}
                        </Badge>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <p style={{ color: 'rgb(var(--fg-3))', fontSize: '0.875rem' }}>No transactions yet.</p>
            )}
          </div>
        </Card>

        <p className="field-hint">
          <ExternalLink size={12} aria-hidden /> Switching templates is under <a href="/dashboard/design">Design</a>.
        </p>
      </div>
    </>
  );
}
