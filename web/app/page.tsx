import Link from 'next/link';
import { ArrowRight, Check, Layers, PenLine, Rocket, ShieldCheck, Sparkles, UserRound } from 'lucide-react';
import { SiteFooter } from '@/components/marketing/SiteFooter';
import { SiteHeader } from '@/components/marketing/SiteHeader';

const JOURNEY = [
  { title: 'Create your account', body: 'Register with an email address and confirm it with a six-digit code.' },
  { title: 'Fill your profile', body: 'Headline, biography, location, social links and a photo.' },
  { title: 'Add your work', body: 'Projects, experience, education, skills, achievements, certifications, writing, research, lab notes and open-source stories.' },
  { title: 'Choose a template', body: 'Two templates today: Reference and Editorial. Switching never touches your content.' },
  { title: 'Preview, then publish', body: 'See exactly what visitors will see. Publishing stores a snapshot; drafts stay private.' },
  { title: 'Share one URL', body: 'Your portfolio lives at /u/your-username and can be unpublished at any time.' },
];

const MODULES = [
  'Profile and social links', 'Projects with a description and links', 'Experience and education',
  'Skills with proficiency', 'Achievements and certifications', 'Technical writing',
  'Research papers', 'Engineering lab notes', 'Open-source contribution stories',
];

export default function LandingPage() {
  return (
    <div className="marketing">
      <SiteHeader />

      <main>
        <section className="hero">
          <span className="eyebrow">
            <Sparkles size={13} aria-hidden /> Developer portfolio platform
          </span>
          <h1>
            Your developer identity,
            <br />
            beautifully built.
          </h1>
          <p className="hero-lede">
            Build, customise and publish a professional developer portfolio from one workspace.
            Showcase your projects, skills, experience and achievements — without maintaining a
            website yourself.
          </p>
          <div className="hero-actions">
            <Link className="btn btn-primary btn-lg" href="/register">
              Create your free portfolio <ArrowRight size={16} aria-hidden />
            </Link>
            <Link className="btn btn-ghost btn-lg" href="/templates">
              Explore templates
            </Link>
          </div>
          <p className="hero-note">Free to start. No credit card.</p>

          {/* A real picture of the dashboard: same shell, same tokens, no invented screens. */}
          <div className="product-preview" role="img" aria-label="Preview of the Developer.OS dashboard">
            <div className="pp-chrome">
              <span className="pp-dot" />
              <span className="pp-dot" />
              <span className="pp-dot" />
              <span className="pp-url">developero.app/dashboard</span>
            </div>
            <div className="pp-body">
              <aside className="pp-side">
                <div className="pp-brand">
                  <span className="brand-mark" aria-hidden>
                    D
                  </span>
                  <span>Developer.OS</span>
                </div>
                {['Overview', 'Profile', 'Projects', 'Experience', 'Skills', 'Design', 'Publishing'].map((item, index) => (
                  <span key={item} className={`pp-nav${index === 0 ? ' is-active' : ''}`}>
                    {item}
                  </span>
                ))}
              </aside>
              <div className="pp-main">
                <div className="pp-title">
                  <h3>Overview</h3>
                  <span className="badge badge-success">Published</span>
                </div>
                <div className="pp-stats">
                  {[
                    ['Portfolio', '100% complete'],
                    ['Projects', '6 published'],
                    ['Template', 'Reference'],
                    ['Public URL', '/u/you'],
                  ].map(([label, value]) => (
                    <div key={label} className="pp-stat">
                      <span>{label}</span>
                      <strong>{value}</strong>
                    </div>
                  ))}
                </div>
                <div className="pp-list">
                  {['Designed a job queue that survived a broker restart', 'Rewrote the billing webhook path to be idempotent', 'Shipped a portfolio template system'].map((row) => (
                    <div key={row} className="pp-row">
                      <span className="pp-row-dot" aria-hidden />
                      {row}
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        <section className="band">
          <div className="band-inner">
            <h2>Everything a developer portfolio needs, in one place</h2>
            <p className="section-lede">
              The dashboard covers the whole of a professional profile, and every section is yours
              alone — no other account can read or change it.
            </p>
            <div className="module-grid">
              {MODULES.map((module) => (
                <div key={module} className="module">
                  <Check size={15} aria-hidden />
                  {module}
                </div>
              ))}
            </div>
          </div>
        </section>

        <section className="band band-alt">
          <div className="band-inner">
            <h2>From empty account to published portfolio</h2>
            <ol className="journey">
              {JOURNEY.map((step, index) => (
                <li key={step.title}>
                  <span className="journey-index">{String(index + 1).padStart(2, '0')}</span>
                  <div>
                    <h3>{step.title}</h3>
                    <p>{step.body}</p>
                  </div>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section className="band">
          <div className="band-inner">
            <div className="feature-row">
              <div className="feature">
                <PenLine size={18} aria-hidden />
                <h3>Editing that keeps drafts private</h3>
                <p>
                  Publishing writes a snapshot. You can keep editing for as long as you like and
                  nothing changes for visitors until you publish again.
                </p>
              </div>
              <div className="feature">
                <Layers size={18} aria-hidden />
                <h3>Templates that only change presentation</h3>
                <p>
                  A template is a component that ships with the app — never code you upload. Your
                  content stays exactly where it is when you switch.
                </p>
              </div>
              <div className="feature">
                <ShieldCheck size={18} aria-hidden />
                <h3>Ownership enforced on the server</h3>
                <p>
                  Every request resolves the owner from your session, not from anything the browser
                  sends. Another account&apos;s row answers 404, not someone else&apos;s data.
                </p>
              </div>
              <div className="feature">
                <UserRound size={18} aria-hidden />
                <h3>AI that drafts, never decides</h3>
                <p>
                  The AI Studio writes a biography, headline or project description. It lands in your
                  drafts; nothing reaches your portfolio until you accept it.
                </p>
              </div>
            </div>
          </div>
        </section>

        <section className="cta-band">
          <div className="cta-inner">
            <Rocket size={22} aria-hidden />
            <h2>Your next opportunity starts with a link.</h2>
            <p>Create an account, fill in what you have done, and publish.</p>
            <Link className="btn btn-primary btn-lg" href="/register">
              Build your portfolio <ArrowRight size={16} aria-hidden />
            </Link>
          </div>
        </section>
      </main>

      <SiteFooter />
    </div>
  );
}
