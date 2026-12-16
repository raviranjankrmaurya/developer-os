import Link from 'next/link';

export default function PortfolioNotFound() {
  return (
    <main className="auth-wrap">
      <div className="auth-card" style={{ textAlign: 'center' }}>
        <h1 className="auth-title">This portfolio is not published</h1>
        <p className="auth-sub">
          The address may be wrong, or the owner has taken their portfolio offline.
        </p>
        <p className="auth-foot">
          <Link href="/">Raviranjan.OS</Link>
        </p>
      </div>
    </main>
  );
}
