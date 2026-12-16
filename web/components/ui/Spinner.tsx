'use client';

export function Spinner({ label, inline = false }: { label?: string; inline?: boolean }) {
  if (inline) {
    return <span className="spinner" aria-hidden />;
  }
  return (
    <div className="loading" role="status">
      <span className="spinner" aria-hidden />
      <span>{label ?? 'Loading'}</span>
    </div>
  );
}
