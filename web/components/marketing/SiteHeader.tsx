'use client';

import Link from 'next/link';
import { useState } from 'react';
import { Menu, X } from 'lucide-react';
import { useAuth } from '@/lib/auth';

const LINKS = [
  { href: '/features', label: 'Features' },
  { href: '/templates', label: 'Templates' },
  { href: '/pricing', label: 'Pricing' },
  { href: '/faq', label: 'FAQ' },
  { href: '/about', label: 'About' },
];

export function SiteHeader() {
  const [open, setOpen] = useState(false);
  const { user, loading } = useAuth();

  return (
    <header className="site-header">
      <div className="site-header-inner">
        <Link href="/" className="brand" aria-label="Developer.OS home">
          <span className="brand-mark" aria-hidden>
            D
          </span>
          <span className="brand-name">
            Developer<span className="brand-dot">.</span>OS
          </span>
        </Link>

        <nav className="site-nav" aria-label="Main">
          {LINKS.map((link) => (
            <Link key={link.href} href={link.href}>
              {link.label}
            </Link>
          ))}
        </nav>

        <div className="site-actions">
          {!loading && user ? (
            <Link className="btn btn-primary" href="/dashboard">
              Open dashboard
            </Link>
          ) : (
            <>
              <Link className="btn btn-ghost" href="/login">
                Sign in
              </Link>
              <Link className="btn btn-primary" href="/register">
                Build your portfolio
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          className="site-menu-button"
          aria-expanded={open}
          aria-controls="mobile-nav"
          aria-label={open ? 'Close menu' : 'Open menu'}
          onClick={() => setOpen((value) => !value)}
        >
          {open ? <X size={20} aria-hidden /> : <Menu size={20} aria-hidden />}
        </button>
      </div>

      {open ? (
        <nav id="mobile-nav" className="site-mobile-nav" aria-label="Main">
          {LINKS.map((link) => (
            <Link key={link.href} href={link.href} onClick={() => setOpen(false)}>
              {link.label}
            </Link>
          ))}
          <Link href={user ? '/dashboard' : '/login'} onClick={() => setOpen(false)}>
            {user ? 'Open dashboard' : 'Sign in'}
          </Link>
          {!user ? (
            <Link className="btn btn-primary" href="/register" onClick={() => setOpen(false)}>
              Build your portfolio
            </Link>
          ) : null}
        </nav>
      ) : null}
    </header>
  );
}
