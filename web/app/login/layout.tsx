import type { Metadata } from 'next';

/** Private screen: never indexed, never followed. */
export const metadata: Metadata = {
  robots: { index: false, follow: false }
};

export default function NoIndexLayout({ children }: { children: React.ReactNode }) {
  return children;
}
