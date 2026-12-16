import type { Metadata } from 'next';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'About — Developer.OS',
  description:
    'Developer.OS is a multi-user developer portfolio platform: one workspace for your profile and work, one public URL to share.',
  alternates: { canonical: '/about' },
};

export default function AboutPage() {
  return (
    <MarketingPage
      eyebrow="About"
      title="A portfolio you do not have to maintain"
      lede="Most developers either keep an ageing side project that renders their CV, or send a PDF. Developer.OS is the third option: a workspace that keeps the content and publishes the page."
    >
      <div className="prose">
        <h2>What it is</h2>
        <p>
          A multi-user platform. Every account owns its own profile, projects, history, writing and
          media, and can publish a portfolio at its own address. Ownership is enforced on the server
          for every request — no account can read or change another&apos;s content.
        </p>

        <h2>What it is not</h2>
        <p>
          It is not a website builder with a drag-and-drop canvas, and it is not a CV generator.
          Templates are components that ship with the application, so nothing you upload is ever
          executed and a template cannot break another account&apos;s page.
        </p>

        <h2>How it is built</h2>
        <p>
          Next.js and TypeScript on the front, Java 21 and Spring Boot on the back, PostgreSQL for
          storage. Publishing writes an immutable snapshot, which is why editing a draft never
          changes the page a visitor is looking at.
        </p>
      </div>
    </MarketingPage>
  );
}
