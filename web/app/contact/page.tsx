import type { Metadata } from 'next';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'Contact — Developer.OS',
  description: 'Get in touch about Developer.OS: accounts, templates, billing or a bug.',
  alternates: { canonical: '/contact' },
};

export default function ContactPage() {
  return (
    <MarketingPage
      eyebrow="Contact"
      title="Talk to the person who built it"
      lede="Developer.OS is a small product. Messages go to the maintainer, not a ticket queue."
    >
      <div className="panel">
        <h2>Email</h2>
        <p>
          <a className="link-strong" href="mailto:raviranjankrmaurya@gmail.com">
            raviranjankrmaurya@gmail.com
          </a>
        </p>
        <p className="mono-note">
          Include the page and what you expected to happen. If the app showed an error, the response
          carries an X-Request-Id header — that value finds the exact request.
        </p>
      </div>

      <div className="panel">
        <h2>Reporting a security issue</h2>
        <p>
          Send it to the same address with &quot;security&quot; in the subject. Please do not open a
          public issue for anything that exposes another account&apos;s data.
        </p>
      </div>
    </MarketingPage>
  );
}
