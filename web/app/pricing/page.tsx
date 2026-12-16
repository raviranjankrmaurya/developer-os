import type { Metadata } from 'next';
import Link from 'next/link';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'Pricing — Developer.OS',
  description:
    'Developer.OS is free to use: every content section and both portfolio templates. A Pro subscription covers premium templates when they launch.',
  alternates: { canonical: '/pricing' },
};

export default function PricingPage() {
  return (
    <MarketingPage
      eyebrow="Pricing"
      title="Free where it matters"
      lede="Every content section, both templates and publishing are free. A subscription exists in the product for premium templates; it is the price the billing system actually charges."
    >
      <div className="grid-2">
        <section className="panel panel-featured">
          <div className="panel-head">
            <h2>Free</h2>
            <span className="badge badge-success">Available now</span>
          </div>
          <p className="price">
            ₹0<span>/forever</span>
          </p>
          <ul className="tick-list">
            <li>Every content section</li>
            <li>Both current templates</li>
            <li>Publish at /u/your-username</li>
            <li>Draft preview and unpublish</li>
            <li>AI Studio with a daily quota</li>
          </ul>
          <Link className="btn btn-primary" href="/register">
            Create your account
          </Link>
        </section>

        <section className="panel">
          <div className="panel-head">
            <h2>Pro</h2>
            <span className="badge badge-warning">Premium templates pending</span>
          </div>
          <p className="price">
            ₹299<span>/month</span>
          </p>
          <ul className="tick-list">
            <li>Covers every premium template while active</li>
            <li>A one-time template purchase stays yours after the subscription ends</li>
            <li>Cancel any time; access runs to the end of the paid period</li>
          </ul>
          <p className="mono-note">
            Checkout currently runs against a sandbox provider — no money moves. It goes live when a
            payment provider is connected.
          </p>
        </section>
      </div>
    </MarketingPage>
  );
}
