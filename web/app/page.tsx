import Link from 'next/link';

export default function LandingPage() {
  return (
    <main className="hero">
      <span className="badge badge-warning">Private beta · dashboard preview</span>
      <h1 style={{ marginTop: 'var(--s-5)' }}>
        One platform.
        <br />
        Every creator gets their own professional identity.
      </h1>
      <p>
        Manage your profile, projects, experience, education, skills, achievements and certifications in
        one place. Publishing to a public portfolio arrives with the portfolio engine.
      </p>
      <div className="hero-actions">
        <Link className="btn btn-primary" href="/register">
          Create your account
        </Link>
        <Link className="btn btn-ghost" href="/login">
          Sign in
        </Link>
      </div>
      <p className="hero-note">
        Portfolio owners manage their own content only. Nothing here is published until the portfolio
        engine is released.
      </p>
    </main>
  );
}
