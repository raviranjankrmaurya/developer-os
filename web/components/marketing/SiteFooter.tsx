import Link from 'next/link';

export function SiteFooter() {
  return (
    <footer className="site-footer">
      <div className="site-footer-inner">
        <div className="site-footer-brand">
          <Link href="/" className="brand">
            <span className="brand-mark" aria-hidden>
              D
            </span>
            <span className="brand-name">
              Developer<span className="brand-dot">.</span>OS
            </span>
          </Link>
          <p>Your professional identity, published.</p>
        </div>

        <div className="site-footer-col">
          <h2>Product</h2>
          <Link href="/features">Features</Link>
          <Link href="/templates">Templates</Link>
          <Link href="/pricing">Pricing</Link>
        </div>

        <div className="site-footer-col">
          <h2>Company</h2>
          <Link href="/about">About</Link>
          <Link href="/contact">Contact</Link>
          <Link href="/faq">FAQ</Link>
        </div>

        <div className="site-footer-col">
          <h2>Account</h2>
          <Link href="/login">Sign in</Link>
          <Link href="/register">Create account</Link>
        </div>
      </div>

      <div className="site-footer-base">
        <span>© {new Date().getFullYear()} Developer.OS</span>
        <span className="build-stamp">web v0.4.0 · 2026-12-16</span>
      </div>
    </footer>
  );
}
