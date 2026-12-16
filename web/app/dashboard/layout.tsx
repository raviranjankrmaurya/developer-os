'use client';

import { useRouter } from 'next/navigation';
import { DashboardShell } from '@/components/dashboard/DashboardShell';

export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  const router = useRouter();
  // "Sync" re-fetches the server data for the current screen — a real action, not a decoration.
  return <DashboardShell onRefresh={() => router.refresh()}>{children}</DashboardShell>;
}
