'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, type ReactNode } from 'react';
import {
  Award,
  BadgeCheck,
  BookOpen,
  FileText,
  FlaskConical,
  GitPullRequest,
  Briefcase,
  CreditCard,
  FolderKanban,
  LayoutDashboard,
  LogOut,
  Palette,
  Rocket,
  ScrollText,
  Sparkles,
  Wand2,
  UserRound,
} from 'lucide-react';
import { useAuth } from '@/lib/auth';
import { Button, Spinner } from './ui';

/** Bump on every real change so a stale build is obvious on screen. */
const BUILD_STAMP = 'v0.3.0 · 2026-12-16';

const NAV = [
  { href: '/dashboard', label: 'Overview', icon: LayoutDashboard },
  { href: '/dashboard/profile', label: 'Profile', icon: UserRound },
  { href: '/dashboard/projects', label: 'Projects', icon: FolderKanban },
  { href: '/dashboard/experience', label: 'Experience', icon: Briefcase },
  { href: '/dashboard/education', label: 'Education', icon: BookOpen },
  { href: '/dashboard/skills', label: 'Skills', icon: Sparkles },
  { href: '/dashboard/achievements', label: 'Achievements', icon: Award },
  { href: '/dashboard/certifications', label: 'Certifications', icon: BadgeCheck },
  { href: '/dashboard/articles', label: 'Writing', icon: FileText },
  { href: '/dashboard/research', label: 'Research', icon: ScrollText },
  { href: '/dashboard/lab', label: 'Engineering Lab', icon: FlaskConical },
  { href: '/dashboard/stories', label: 'Contribution Stories', icon: GitPullRequest },
  { href: '/dashboard/design', label: 'Design', icon: Palette },
  { href: '/dashboard/ai', label: 'AI Studio', icon: Wand2 },
  { href: '/dashboard/publish', label: 'Publishing', icon: Rocket },
  { href: '/dashboard/billing', label: 'Billing', icon: CreditCard },
];

export function AppShell({ title, children }: { title: string; children: ReactNode }) {
  const { user, loading, signOut } = useAuth();
  const pathname = usePathname();
  const router = useRouter();

  useEffect(() => {
    if (!loading && !user) router.replace('/login');
  }, [loading, user, router]);

  if (loading) {
    return (
      <div className="auth-wrap">
        <Spinner label="Checking your session" />
      </div>
    );
  }

  if (!user) {
    return (
      <div className="auth-wrap">
        <Spinner label="Redirecting to sign in" />
      </div>
    );
  }

  const initials = (user.displayName ?? user.username).slice(0, 2);

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark" aria-hidden>
            R
          </span>
          <div>
            <div className="brand-name">Raviranjan.OS</div>
            <div className="brand-sub">portfolio studio</div>
          </div>
        </div>

        <nav className="nav" aria-label="Portfolio sections">
          {NAV.map(({ href, label, icon: Icon }) => (
            <Link
              key={href}
              href={href}
              className="nav-link"
              aria-current={pathname === href ? 'page' : undefined}
            >
              <Icon size={16} aria-hidden />
              {label}
            </Link>
          ))}
        </nav>

        <div style={{ marginTop: 'auto', padding: '0 var(--s-3)', fontFamily: 'var(--font-mono)', fontSize: '0.6875rem', color: 'rgb(var(--fg-3))' }}>
          web {BUILD_STAMP}
        </div>
      </aside>

      <div className="main">
        <header className="topbar">
          <span className="topbar-title">{title}</span>
          <div className="topbar-user">
            <span className="topbar-meta">@{user.username}</span>
            <span className="avatar" aria-hidden>
              {initials}
            </span>
            <Button variant="ghost" onClick={() => void signOut()} aria-label="Sign out">
              <LogOut size={15} aria-hidden />
              Sign out
            </Button>
          </div>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}

export function PageHead({ title, lede, action }: { title: string; lede: string; action?: ReactNode }) {
  return (
    <div className="page-head">
      <div>
        <h1>{title}</h1>
        <p className="page-lede">{lede}</p>
      </div>
      {action}
    </div>
  );
}
