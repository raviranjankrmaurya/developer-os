import type { ReactNode } from 'react';
import { SiteFooter } from './SiteFooter';
import { SiteHeader } from './SiteHeader';

/** Every public marketing page shares this frame. */
export function MarketingPage({
  eyebrow,
  title,
  lede,
  children,
}: {
  eyebrow?: string;
  title: string;
  lede?: string;
  children: ReactNode;
}) {
  return (
    <div className="marketing">
      <SiteHeader />
      <main className="marketing-main">
        <header className="mkt-head">
          {eyebrow ? <span className="mkt-eyebrow">{eyebrow}</span> : null}
          <h1>{title}</h1>
          {lede ? <p className="mkt-lede">{lede}</p> : null}
        </header>
        {children}
      </main>
      <SiteFooter />
    </div>
  );
}
