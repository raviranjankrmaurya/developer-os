import type { PortfolioSnapshot } from '@/lib/portfolio';

function period(start: string, end?: string | null, current?: boolean) {
  return `${start?.slice(0, 7) ?? ''} — ${current ? 'Present' : end ? end.slice(0, 7) : '—'}`;
}

/**
 * Template #2 — Editorial. A different visual identity on purpose: serif display type, ruled
 * sections, a numbered index. It consumes the same snapshot as every other template.
 */
export function EditorialTemplate({ portfolio }: { portfolio: PortfolioSnapshot }) {
  const name = portfolio.fullName ?? portfolio.displayName ?? portfolio.username;

  return (
    <div className="ed">
      <header className="ed-masthead">
        <p className="ed-kicker">
          {portfolio.availableForHire ? 'Available for work' : 'Portfolio'}
          {portfolio.location ? ` — ${portfolio.location}` : ''}
        </p>
        <h1 className="ed-name">{name}</h1>
        {portfolio.headline ? <p className="ed-standfirst">{portfolio.headline}</p> : null}
        <div className="ed-meta">
          {(portfolio.socialLinks ?? []).map((link) => (
            <a key={link.url} href={link.url} target="_blank" rel="me noopener noreferrer">
              {link.platform}
            </a>
          ))}
          {portfolio.contactEmail ? <a href={`mailto:${portfolio.contactEmail}`}>Email</a> : null}
          {portfolio.resumeUrl ? (
            <a href={portfolio.resumeUrl} target="_blank" rel="noopener noreferrer">
              CV
            </a>
          ) : null}
        </div>
      </header>

      {portfolio.bio || portfolio.currentFocus ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">01</span>
            <h2 className="ed-section-title">About</h2>
          </div>
          <div className="ed-section-body">
            {portfolio.bio ? <p className="ed-lede">{portfolio.bio}</p> : null}
            {portfolio.currentFocus ? <p className="ed-body">{portfolio.currentFocus}</p> : null}
          </div>
        </section>
      ) : null}

      {(portfolio.experiences ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">02</span>
            <h2 className="ed-section-title">Experience</h2>
          </div>
          <div className="ed-section-body">
            <ul className="ed-list">
              {(portfolio.experiences ?? []).map((item) => (
                <li key={`${item.company}-${item.startDate}`}>
                  <p className="ed-list-meta">{period(item.startDate, item.endDate, item.current)}</p>
                  <p className="ed-list-title">
                    {item.role}, <em>{item.company}</em>
                  </p>
                  {item.description ? <p className="ed-body">{item.description}</p> : null}
                </li>
              ))}
            </ul>
          </div>
        </section>
      ) : null}

      {(portfolio.projects ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">03</span>
            <h2 className="ed-section-title">Selected work</h2>
          </div>
          <div className="ed-section-body">
            <ul className="ed-list">
              {(portfolio.projects ?? []).map((project) => (
                <li key={project.id}>
                  <p className="ed-list-title">{project.title}</p>
                  <p className="ed-body">{project.shortSummary}</p>
                  <p className="ed-links">
                    {project.liveDemoUrl ? (
                      <a href={project.liveDemoUrl} target="_blank" rel="noopener noreferrer">
                        Visit
                      </a>
                    ) : null}
                    {project.githubRepoUrl ? (
                      <a href={project.githubRepoUrl} target="_blank" rel="noopener noreferrer">
                        Source
                      </a>
                    ) : null}
                  </p>
                </li>
              ))}
            </ul>
          </div>
        </section>
      ) : null}

      {(portfolio.skills ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">04</span>
            <h2 className="ed-section-title">Practice</h2>
          </div>
          <div className="ed-section-body">
            <p className="ed-body">{(portfolio.skills ?? []).map((skill) => skill.name).join(' · ')}</p>
          </div>
        </section>
      ) : null}

      {(portfolio.education ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">05</span>
            <h2 className="ed-section-title">Education</h2>
          </div>
          <div className="ed-section-body">
            <ul className="ed-list">
              {(portfolio.education ?? []).map((item) => (
                <li key={`${item.institution}-${item.startDate}`}>
                  <p className="ed-list-meta">{period(item.startDate, item.endDate)}</p>
                  <p className="ed-list-title">
                    {item.degree}, <em>{item.field}</em>
                  </p>
                  <p className="ed-body">{item.institution}</p>
                </li>
              ))}
            </ul>
          </div>
        </section>
      ) : null}

      {(portfolio.achievements ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">06</span>
            <h2 className="ed-section-title">Recognition</h2>
          </div>
          <div className="ed-section-body">
            <ul className="ed-list">
              {(portfolio.achievements ?? []).map((item) => (
                <li key={item.title}>
                  <p className="ed-list-title">{item.title}</p>
                  <p className="ed-body">
                    {item.organization} — {item.date}
                  </p>
                </li>
              ))}
            </ul>
          </div>
        </section>
      ) : null}

      {(portfolio.certifications ?? []).length > 0 ? (
        <section className="ed-section">
          <div className="ed-section-head">
            <span className="ed-index">07</span>
            <h2 className="ed-section-title">Certifications</h2>
          </div>
          <div className="ed-section-body">
            <ul className="ed-list">
              {(portfolio.certifications ?? []).map((item) => (
                <li key={item.title}>
                  <p className="ed-list-title">{item.title}</p>
                  <p className="ed-body">
                    {item.issuer} — {item.issueDate}
                  </p>
                </li>
              ))}
            </ul>
          </div>
        </section>
      ) : null}

      <footer className="ed-footer">
        <span>
          {name} · @{portfolio.username}
        </span>
        <span>template editorial</span>
      </footer>
    </div>
  );
}
