import type { Metadata } from 'next';
import { MarketingPage } from '@/components/marketing/MarketingPage';

export const metadata: Metadata = {
  title: 'FAQ — Developer.OS',
  description:
    'Answers about verification, publishing, templates, privacy and billing in Developer.OS.',
  alternates: { canonical: '/faq' },
};

const QUESTIONS = [
  {
    q: 'How do I verify my account?',
    a: 'Registration sends a six-digit code. Until the code is entered the account cannot sign in. If the code does not arrive by email, the verify screen can issue a new one.',
  },
  {
    q: 'Who can see my portfolio?',
    a: 'Nobody until you publish. Drafts are unreachable on public routes, and the preview link is signed and short-lived. Publishing makes /u/your-username public; unpublishing takes it down immediately.',
  },
  {
    q: 'Does editing change my published page?',
    a: 'No. Publishing stores a snapshot. You can keep editing, and visitors keep seeing the published version until you publish again.',
  },
  {
    q: 'Can I change template later?',
    a: 'Yes. A template changes presentation only; your content stays where it is. The published page keeps its template until you publish again.',
  },
  {
    q: 'Can another account read my data?',
    a: 'No. Every request resolves the owner from your session, not from anything the browser sends. Another account asking for your row receives a 404.',
  },
  {
    q: 'Is billing live?',
    a: 'Not yet. Checkout runs against a sandbox provider, so no money moves. The pricing shown is what the billing system will charge once a payment provider is connected.',
  },
  {
    q: 'What happens to my data if I delete my account?',
    a: 'Account deletion removes the account and its content. It is a deliberate action and is not reversible.',
  },
];

export default function FaqPage() {
  return (
    <MarketingPage
      eyebrow="FAQ"
      title="Questions worth answering plainly"
      lede="If something here is unclear, the contact page reaches a person."
    >
      <div className="faq">
        {QUESTIONS.map((item) => (
          <details key={item.q} className="faq-item">
            <summary>{item.q}</summary>
            <p>{item.a}</p>
          </details>
        ))}
      </div>
    </MarketingPage>
  );
}
