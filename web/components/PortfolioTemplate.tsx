import type { PortfolioSnapshot } from '@/lib/portfolio';

function formatPeriod(start: string, end?: string | null, current?: boolean) {
  const from = start?.slice(0, 7) ?? '';
  const to = current ? 'Present' : end ? end.slice(0, 7) : '—';
  return `${from} — ${to}`;
}

/**
 * Template #1 — the reference design. Every published portfolio renders through a component like
 * this one, and a template only ever consumes the snapshot: it cannot reach the database, and it
 * cannot run code supplied by a user.
 */
export function PortfolioTemplate({ portfolio }: { portfolio: PortfolioSnapshot }) {
  const skills = portfolio.skills ?? [];
  const featuredSkills = skills.filter((skill) => skill.featured);
  const shownSkills = featuredSkills.length > 0 ? featuredSkills : skills;

  return (
    <div className="pf">
      <header className="pf-hero">
        {portfolio.avatarUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img className="pf-avatar" src={portfolio.avatarUrl} alt={portfolio.fullName ?? portfolio.username} />
        ) : (
          <span className="pf-avatar pf-avatar-fallback" aria-hidden>
            {(portfolio.fullName ?? portfolio.username).slice(0, 1).toUpperCase()}
          </span>
        )}
        <div className="pf-hero-text">
          <p className="pf-eyebrow">
            {portfolio.availableForHire ? 'Open to opportunities' : 'Portfolio'}
            {portfolio.location ? ` · ${portfolio.location}` : ''}
          </p>
          <h1 className="pf-name">{portfolio.fullName ?? portfolio.displayName ?? portfolio.username}</h1>
          {portfolio.headline ? <p className="pf-headline">{portfolio.headline}</p> : null}
          {portfolio.bio ? <p className="pf-bio">{portfolio.bio}</p> : null}
          <div className="pf-links">
            {(portfolio.socialLinks ?? []).map((link) => (
              <a key={link.url} href={link.url} rel="me noopener noreferrer" target="_blank">
                {link.platform}
              </a>
            ))}
            {portfolio.resumeUrl ? (
              <a href={portfolio.resumeUrl} target="_blank" rel="noopener noreferrer">
                Résumé
              </a>
            ) : null}
            {portfolio.contactEmail ? <a href={`mailto:${portfolio.contactEmail}`}>Email</a> : null}
          </div>
        </div>
      </header>

      {portfolio.currentFocus ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Focus</h2>
          <p className="pf-prose">{portfolio.currentFocus}</p>
        </section>
      ) : null}

      {(portfolio.experiences ?? []).length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Experience</h2>
          <ul className="pf-timeline">
            {(portfolio.experiences ?? []).map((item) => (
              <li key={`${item.company}-${item.startDate}`} className="pf-timeline-item">
                <div className="pf-timeline-meta">{formatPeriod(item.startDate, item.endDate, item.current)}</div>
                <div>
                  <h3 className="pf-item-title">
                    {item.role} · {item.company}
                  </h3>
                  {item.description ? <p className="pf-prose">{item.description}</p> : null}
                  {item.technologies ? <p className="pf-tags">{item.technologies}</p> : null}
                </div>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {(portfolio.projects ?? []).length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Projects</h2>
          <div className="pf-projects">
            {(portfolio.projects ?? []).map((project) => (
              <article key={project.id} className="pf-project">
                <h3 className="pf-item-title">{project.title}</h3>
                {project.category ? <p className="pf-eyebrow">{project.category}</p> : null}
                <p className="pf-prose">{project.shortSummary}</p>
                <div className="pf-links">
                  {project.liveDemoUrl ? (
                    <a href={project.liveDemoUrl} target="_blank" rel="noopener noreferrer">
                      Live
                    </a>
                  ) : null}
                  {project.githubRepoUrl ? (
                    <a href={project.githubRepoUrl} target="_blank" rel="noopener noreferrer">
                      Source
                    </a>
                  ) : null}
                </div>
              </article>
            ))}
          </div>
        </section>
      ) : null}

      {shownSkills.length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Skills</h2>
          <ul className="pf-skills">
            {shownSkills.map((skill) => (
              <li key={skill.name}>
                <span>{skill.name}</span>
                {typeof skill.proficiency === 'number' ? (
                  <span className="pf-skill-bar" aria-hidden>
                    <span style={{ width: `${Math.max(0, Math.min(100, skill.proficiency))}%` }} />
                  </span>
                ) : null}
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {(portfolio.education ?? []).length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Education</h2>
          <ul className="pf-timeline">
            {(portfolio.education ?? []).map((item) => (
              <li key={`${item.institution}-${item.startDate}`} className="pf-timeline-item">
                <div className="pf-timeline-meta">{formatPeriod(item.startDate, item.endDate)}</div>
                <div>
                  <h3 className="pf-item-title">
                    {item.degree}, {item.field}
                  </h3>
                  <p className="pf-prose">{item.institution}</p>
                </div>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {(portfolio.achievements ?? []).length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Achievements</h2>
          <ul className="pf-list">
            {(portfolio.achievements ?? []).map((item) => (
              <li key={item.title}>
                <strong>{item.title}</strong> — {item.organization}
                <span className="pf-timeline-meta"> {item.date}</span>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      {(portfolio.certifications ?? []).length > 0 ? (
        <section className="pf-section">
          <h2 className="pf-section-title">Certifications</h2>
          <ul className="pf-list">
            {(portfolio.certifications ?? []).map((item) => (
              <li key={item.title}>
                {item.credentialUrl ? (
                  <a href={item.credentialUrl} target="_blank" rel="noopener noreferrer">
                    <strong>{item.title}</strong>
                  </a>
                ) : (
                  <strong>{item.title}</strong>
                )}{' '}
                — {item.issuer}
                <span className="pf-timeline-meta"> {item.issueDate}</span>
              </li>
            ))}
          </ul>
        </section>
      ) : null}

      <footer className="pf-footer">
        <span>
          {portfolio.fullName ?? portfolio.username} · @{portfolio.username}
        </span>
        <span>Built with Raviranjan.OS</span>
      </footer>
    </div>
  );
}
