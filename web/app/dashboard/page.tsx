'use client';

import { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { Alert, Badge, Spinner } from '@/components/ui';
import { api, ApiError, type Profile } from '@/lib/api';

type Counts = {
  projects: number;
  skills: number;
  experience: number;
  education: number;
  achievements: number;
  certifications: number;
  articles: number;
  research: number;
  lab: number;
  stories: number;
};

type PublicationStatus = { status: string; version: number; publishedAt: string | null; publicUrl: string | null; publicPath?: string | null };

const EMPTY: Counts = {
  projects: 0, skills: 0, experience: 0, education: 0,
  achievements: 0, certifications: 0, articles: 0, research: 0, lab: 0, stories: 0,
};

export default function DashboardOverview() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [counts, setCounts] = useState<Counts>(EMPTY);
  const [publication, setPublication] = useState<PublicationStatus | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [p, projects, skills, experience, education, achievements, certifications, articles, research, lab, stories, pub] =
        await Promise.all([
          api<Profile>('/api/v1/me/profile'),
          api<{ totalElements?: number; content?: unknown[] }>('/api/v1/me/projects?size=1'),
          api<unknown[]>('/api/v1/me/skills'),
          api<unknown[]>('/api/v1/me/experiences'),
          api<unknown[]>('/api/v1/me/education'),
          api<unknown[]>('/api/v1/me/achievements'),
          api<unknown[]>('/api/v1/me/certifications'),
          api<unknown[]>('/api/v1/me/articles'),
          api<unknown[]>('/api/v1/me/research'),
          api<unknown[]>('/api/v1/me/lab'),
          api<unknown[]>('/api/v1/me/stories'),
          api<PublicationStatus>('/api/v1/me/portfolio/status'),
        ]);

      setProfile(p);
      setPublication(pub);
      setCounts({
        projects: projects.totalElements ?? projects.content?.length ?? 0,
        skills: skills.length,
        experience: experience.length,
        education: education.length,
        achievements: achievements.length,
        certifications: certifications.length,
        articles: articles.length,
        research: research.length,
        lab: lab.length,
        stories: stories.length,
      });
      setError(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load your workspace.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading) return <Spinner label="Loading your workspace" />;

  const checks: { label: string; href: string; done: boolean; count?: number }[] = [
    { label: 'Profile and social links', href: '/dashboard/profile', done: Boolean(profile?.fullName && profile?.headline && profile?.bio) },
    { label: 'Projects', href: '/dashboard/projects', done: counts.projects > 0, count: counts.projects },
    { label: 'Experience', href: '/dashboard/experience', done: counts.experience > 0, count: counts.experience },
    { label: 'Education', href: '/dashboard/education', done: counts.education > 0, count: counts.education },
    { label: 'Skills', href: '/dashboard/skills', done: counts.skills > 0, count: counts.skills },
    { label: 'Achievements', href: '/dashboard/achievements', done: counts.achievements > 0, count: counts.achievements },
    { label: 'Certifications', href: '/dashboard/certifications', done: counts.certifications > 0, count: counts.certifications },
  ];
  const completion = Math.round((checks.filter((c) => c.done).length / checks.length) * 100);
  const published = publication?.status === 'PUBLISHED';

  const cards = [
    { label: 'Total projects', value: counts.projects, note: 'Your own work', href: '/dashboard/projects' },
    { label: 'Skills', value: counts.skills, note: 'Private to you', href: '/dashboard/skills' },
    { label: 'Timeline entries', value: counts.experience + counts.education, note: `${counts.experience} experience · ${counts.education} education`, href: '/dashboard/experience' },
    { label: 'Achievements', value: counts.achievements, note: 'Awards and recognition', href: '/dashboard/achievements' },
    { label: 'Certifications', value: counts.certifications, note: 'Verified credentials', href: '/dashboard/certifications' },
    { label: 'Writing', value: counts.articles, note: 'Technical articles', href: '/dashboard/articles' },
    { label: 'Research papers', value: counts.research, note: 'Papers and preprints', href: '/dashboard/research' },
    { label: 'Engineering lab', value: counts.lab, note: 'Experiments', href: '/dashboard/lab' },
    { label: 'Contribution stories', value: counts.stories, note: 'Open-source work', href: '/dashboard/stories' },
    { label: 'Profile complete', value: `${completion}%`, note: completion === 100 ? 'Ready to publish' : 'Finish the checklist below', href: '/dashboard/profile' },
  ];

  return (
    <>
      <div className="dash-head">
        <h1>Platform telemetry</h1>
        <p>Everything your account holds right now. Numbers come from your own records, nothing is estimated.</p>
      </div>

      {error ? <Alert>{error}</Alert> : null}

      <section className="stat-grid">
        {cards.map((card) => (
          <Link key={card.label} href={card.href} className="stat-card">
            <span className="stat-card-label">{card.label}</span>
            <strong className="stat-card-value">{card.value}</strong>
            <span className="stat-card-note">{card.note}</span>
          </Link>
        ))}
      </section>

      <section className="panel-grid">
        <div className="dash-panel">
          <div className="dash-panel-head">
            <h2>Finish your profile</h2>
            <Badge tone={completion === 100 ? 'success' : 'warning'}>{completion === 100 ? 'Complete' : 'In progress'}</Badge>
          </div>
          <ul className="check-list">
            {checks.map((check) => (
              <li key={check.label}>
                <Link href={check.href}>
                  <span className={check.done ? 'check-done' : 'check-todo'} aria-hidden>{check.done ? '✓' : '○'}</span>
                  <span>{check.label}</span>
                  <span className="check-count">{check.count ?? (check.done ? '' : '')}</span>
                  <span aria-hidden>→</span>
                </Link>
              </li>
            ))}
          </ul>
        </div>

        <div className="dash-panel">
          <div className="dash-panel-head">
            <h2>Portfolio status</h2>
            <Badge tone={published ? 'success' : 'neutral'}>{published ? 'Published' : 'Draft'}</Badge>
          </div>
          <dl className="kv">
            <div><dt>Version</dt><dd>{publication?.version ?? 0}</dd></div>
            <div><dt>Published at</dt><dd>{publication?.publishedAt ? new Date(publication.publishedAt).toLocaleString() : '—'}</dd></div>
            <div><dt>Public URL</dt><dd>{publication?.publicUrl ?? publication?.publicPath ?? 'Not published yet'}</dd></div>
          </dl>
          <Link className="btn btn-primary" href="/dashboard/publish">Manage publishing</Link>
        </div>
      </section>
    </>
  );
}
