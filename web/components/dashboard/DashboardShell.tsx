'use client';

import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useState, type ReactNode } from 'react';
import {
  Award,
  BadgeCheck,
  BookOpen,
  Briefcase,
  CreditCard,
  FileText,
  FlaskConical,
  FolderKanban,
  GitPullRequest,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Moon,
  Palette,
  Rocket,
  RefreshCw,
  ScrollText,
  Sparkles,
  Sun,
  UserRound,
  Wand2,
} from 'lucide-react';
import { useAuth } from '@/lib/auth';
import { Spinner } from '@/components/ui';

/** Mirrors the sidebar groups of the original Raviranjan.OS admin, without the dead entries. */
const GROUPS: { label: string; items: { href: string; label: string; icon: typeof LayoutDashboard }[] }[] = [
  {
    label: 'Operating system',
    items: [
      { href: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { href: '/dashboard/profile', label: 'Profile & Bio', icon: UserRound },
      { href: '/dashboard/design', label: 'Homepage Builder', icon: Palette },
      { href: '/dashboard/ai', label: 'AI Assistant', icon: Wand2 },
      { href: '/dashboard/publish', label: 'Publishing', icon: Rocket },
      { href: '/dashboard/billing', label: 'Billing', icon: CreditCard },
    ],
  },
  {
    label: 'Engineering',
    items: [
      { href: '/dashboard/projects', label: 'Projects', icon: FolderKanban },
      { href: '/dashboard/lab', label: 'Engineering Lab', icon: FlaskConical },
    ],
  },
  {
    label: 'Knowledge & career',
    items: [
      { href: '/dashboard/skills', label: 'Skills Matrix', icon: Sparkles },
      { href: '/dashboard/experience', label: 'Internships & Career', icon: Briefcase },
      { href: '/dashboard/education', label: 'Education', icon: GraduationCap },
      { href: '/dashboard/achievements', label: 'Achievements', icon: Award },
      { href: '/dashboard/certifications', label: 'Certifications', icon: BadgeCheck },
    ],
  },
  {
    label: 'Writing & research',
    items: [
      { href: '/dashboard/articles', label: 'Technical Writing', icon: FileText },
      { href: '/dashboard/research', label: 'Research Papers', icon: ScrollText },
      { href: '/dashboard/stories', label: 'Contribution Stories', icon: GitPullRequest },
    ],
  },
];

const TITLES: Record<string, string> = {
  '/dashboard': 'Dashboard',
  '/dashboard/profile': 'Profile & Bio',
  '/dashboard/projects': 'Projects',
  '/dashboard/experience': 'Internships & Career',
  '/dashboard/education': 'Education',
  '/dashboard/skills': 'Skills Matrix',
  '/dashboard/achievements': 'Achievements',
  '/dashboard/certifications': 'Certifications',
  '/dashboard/articles': 'Technical Writing',
  '/dashboard/research': 'Research Papers',
  '/dashboard/lab': 'Engineering Lab',
  '/dashboard/stories': 'Contribution Stories',
  '/dashboard/design': 'Homepage Builder',
  '/dashboard/ai': 'AI Assistant',
  '/dashboard/publish': 'Publishing',
  '/dashboard/billing': 'Billing',
};

type Theme = 'dark' | 'light';

export function DashboardShell({ children, onRefresh }: { children: ReactNode; onRefresh?: () => void }) {
  const { user, loading, signOut } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const [theme, setTheme] = useState<Theme>('dark');
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    if (!loading && !user) router.replace('/login');
  }, [loading, user, router]);

  useEffect(() => {
    const stored = (localStorage.getItem('ros.theme') as Theme | null) ?? 'dark';
    setTheme(stored);
    document.documentElement.classList.remove('dark', 'light');
    document.documentElement.classList.add(stored);
  }, []);

  const applyTheme = (next: Theme) => {
    setTheme(next);
    localStorage.setItem('ros.theme', next);
    document.documentElement.classList.remove('dark', 'light');
    document.documentElement.classList.add(next);
  };

  if (loading || !user) {
    return (
      <div className="dash-loading">
        <Spinner label="Loading your workspace" />
      </div>
    );
  }

  return (
    <div className={`dash${menuOpen ? ' dash--menu' : ''}`}>
      <aside className="dash-side">
        <div className="dash-brand">
          <span className="brand-mark" aria-hidden>
            R
          </span>
          <div>
            <strong>Developer.OS</strong>
            <span>portfolio studio</span>
          </div>
        </div>

        <nav className="dash-nav" aria-label="Dashboard">
          {GROUPS.map((group) => (
            <div key={group.label} className="dash-group">
              <span className="dash-group-label">{group.label}</span>
              {group.items.map((item) => {
                const active = pathname === item.href;
                const Icon = item.icon;
                return (
                  <Link key={item.href} href={item.href} className={`dash-link${active ? ' is-active' : ''}`} aria-current={active ? 'page' : undefined}>
                    <Icon size={16} aria-hidden />
                    <span>{item.label}</span>
                  </Link>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="dash-side-foot">
          <button type="button" className="dash-user" onClick={() => void signOut()}>
            <span className="dash-avatar" aria-hidden>
              {(user.username ?? 'U').slice(0, 2).toUpperCase()}
            </span>
            <span className="dash-user-name">@{user.username}</span>
            <LogOut size={14} aria-hidden />
          </button>
          <span className="dash-stamp">web v0.5.0 · 2026-12-16</span>
        </div>
      </aside>

      <div className="dash-main">
        <header className="dash-top">
          <div className="dash-crumbs">
            <span>Developer.OS</span>
            <span aria-hidden>›</span>
            <strong>{TITLES[pathname] ?? 'Dashboard'}</strong>
          </div>

          <div className="dash-actions">
            <div className="theme-switch" role="group" aria-label="Theme">
              <button type="button" onClick={() => applyTheme('light')} aria-pressed={theme === 'light'} aria-label="Light theme">
                <Sun size={14} aria-hidden />
              </button>
              <button type="button" onClick={() => applyTheme('dark')} aria-pressed={theme === 'dark'} aria-label="Dark theme">
                <Moon size={14} aria-hidden />
              </button>
            </div>

            <Link className="dash-action dash-action--primary" href="/dashboard/ai">
              <Sparkles size={14} aria-hidden /> Ask AI
            </Link>
            <Link className="dash-action" href="/dashboard/profile">
              <UserRound size={14} aria-hidden /> Credentials
            </Link>
            {onRefresh ? (
              <button type="button" className="dash-action" onClick={onRefresh}>
                <RefreshCw size={14} aria-hidden /> Sync
              </button>
            ) : null}
            <button type="button" className="dash-action" onClick={() => setMenuOpen((v) => !v)} aria-expanded={menuOpen} aria-label="Toggle menu" data-mobile-only>
              ☰
            </button>
          </div>
        </header>

        <main className="dash-content">{children}</main>
      </div>
    </div>
  );
}
