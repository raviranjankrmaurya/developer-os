'use client';

import { usePathname } from 'next/navigation';
import { AppShell } from '@/components/AppShell';

const TITLES: Record<string, string> = {
  '/dashboard': 'Overview',
  '/dashboard/profile': 'Profile',
  '/dashboard/projects': 'Projects',
  '/dashboard/experience': 'Experience',
  '/dashboard/education': 'Education',
  '/dashboard/skills': 'Skills',
  '/dashboard/achievements': 'Achievements',
  '/dashboard/certifications': 'Certifications',
  '/dashboard/articles': 'Technical writing',
  '/dashboard/research': 'Research papers',
  '/dashboard/lab': 'Engineering lab',
  '/dashboard/stories': 'Contribution stories',
  '/dashboard/design': 'Design',
  '/dashboard/ai': 'AI Studio',
  '/dashboard/publish': 'Publishing',
  '/dashboard/billing': 'Billing',
};

export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  return <AppShell title={TITLES[pathname] ?? 'Dashboard'}>{children}</AppShell>;
}
