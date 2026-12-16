'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { ArrowRight } from 'lucide-react';
import { api, ApiError, type Profile, type Project } from '@/lib/api';
import { Alert, Badge, Card, CardHeader, Spinner } from '@/components/ui';
import { PageHead } from '@/components/AppShell';

type Snapshot = {
  profile: Profile | null;
  projects: number;
  experience: number;
  education: number;
  skills: number;
  achievements: number;
  certifications: number;
};

const EMPTY: Snapshot = {
  profile: null,
  projects: 0,
  experience: 0,
  education: 0,
  skills: 0,
  achievements: 0,
  certifications: 0,
};

function completion(snapshot: Snapshot): { percent: number; missing: string[] } {
  const checks: [string, boolean][] = [
    ['Full name', Boolean(snapshot.profile?.fullName)],
    ['Headline', Boolean(snapshot.profile?.headline)],
    ['Biography', Boolean(snapshot.profile?.bio)],
    ['Location', Boolean(snapshot.profile?.location)],
    ['Social links', (snapshot.profile?.socialLinks?.length ?? 0) > 0],
    ['A project', snapshot.projects > 0],
    ['An experience entry', snapshot.experience > 0],
    ['A skill', snapshot.skills > 0],
  ];
  const done = checks.filter(([, ok]) => ok).length;
  return {
    percent: Math.round((done / checks.length) * 100),
    missing: checks.filter(([, ok]) => !ok).map(([label]) => label),
  };
}

export default function DashboardOverview() {
  const [snapshot, setSnapshot] = useState<Snapshot>(EMPTY);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      try {
        const [profile, projects, experience, education, skills, achievements, certifications] =
          await Promise.all([
            api<Profile>('/api/v1/me/profile'),
            api<{ content: Project[]; totalElements?: number }>('/api/v1/me/projects?size=1'),
            api<unknown[]>('/api/v1/me/experiences'),
            api<unknown[]>('/api/v1/me/education'),
            api<unknown[]>('/api/v1/me/skills'),
            api<unknown[]>('/api/v1/me/achievements'),
            api<unknown[]>('/api/v1/me/certifications'),
          ]);
        setSnapshot({
          profile,
          projects: projects.totalElements ?? projects.content?.length ?? 0,
          experience: experience.length,
          education: education.length,
          skills: skills.length,
          achievements: achievements.length,
          certifications: certifications.length,
        });
      } catch (e) {
        setError(e instanceof ApiError ? e.message : 'Could not load your portfolio.');
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  if (loading) return <Spinner label="Loading your portfolio" />;

  const { percent, missing } = completion(snapshot);

  return (
    <>
      <PageHead
        title="Overview"
        lede="What your portfolio contains right now. Publishing to a public page arrives with the portfolio engine."
      />

      {error ? <Alert>{error}</Alert> : null}

      <div className="stack">
        <div className="stats">
          <div className="stat">
            <div className="stat-label">Profile complete</div>
            <div className="stat-value">{percent}%</div>
            <div className="stat-note">{missing.length === 0 ? 'Everything filled in' : `Missing: ${missing[0]}`}</div>
          </div>
          <div className="stat">
            <div className="stat-label">Projects</div>
            <div className="stat-value">{snapshot.projects}</div>
            <div className="stat-note">All drafts</div>
          </div>
          <div className="stat">
            <div className="stat-label">Skills</div>
            <div className="stat-value">{snapshot.skills}</div>
            <div className="stat-note">Private to you</div>
          </div>
          <div className="stat">
            <div className="stat-label">Timeline entries</div>
            <div className="stat-value">{snapshot.experience + snapshot.education}</div>
            <div className="stat-note">
              {snapshot.experience} experience · {snapshot.education} education
            </div>
          </div>
        </div>

        <Card>
          <CardHeader
            title="Finish your profile"
            subtitle="These sections make a portfolio worth reading."
            action={<Badge tone={percent === 100 ? 'success' : 'warning'}>{percent === 100 ? 'Complete' : 'In progress'}</Badge>}
          />
          <div className="card-body">
            <ul style={{ listStyle: 'none', padding: 0, margin: 0, display: 'grid', gap: '10px' }}>
              {[
                { href: '/dashboard/profile', label: 'Profile and social links', count: snapshot.profile?.socialLinks?.length ?? 0 },
                { href: '/dashboard/projects', label: 'Projects', count: snapshot.projects },
                { href: '/dashboard/experience', label: 'Experience', count: snapshot.experience },
                { href: '/dashboard/education', label: 'Education', count: snapshot.education },
                { href: '/dashboard/skills', label: 'Skills', count: snapshot.skills },
                { href: '/dashboard/achievements', label: 'Achievements', count: snapshot.achievements },
                { href: '/dashboard/certifications', label: 'Certifications', count: snapshot.certifications },
              ].map((item) => (
                <li key={item.href}>
                  <Link
                    href={item.href}
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      padding: '10px 12px',
                      borderRadius: 10,
                      border: '1px solid rgb(var(--line))',
                      color: 'rgb(var(--fg))',
                    }}
                  >
                    <span>{item.label}</span>
                    <span style={{ display: 'flex', alignItems: 'center', gap: 10, color: 'rgb(var(--fg-3))' }}>
                      <span style={{ fontFamily: 'var(--font-mono)' }}>{item.count}</span>
                      <ArrowRight size={15} aria-hidden />
                    </span>
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        </Card>
      </div>
    </>
  );
}
