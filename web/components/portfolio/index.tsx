import type { PortfolioSnapshot } from '@/lib/portfolio';
import { PortfolioTemplate } from '@/components/PortfolioTemplate';
import { EditorialTemplate } from './EditorialTemplate';

type TemplateProps = { portfolio: PortfolioSnapshot };

/**
 * The rendering side of the template registry. The backend stores a slug and rejects any slug it
 * does not ship a component for; this map decides which component renders it. An unknown slug
 * falls back to the reference design rather than rendering nothing.
 */
const TEMPLATES: Record<string, (props: TemplateProps) => JSX.Element> = {
  reference: PortfolioTemplate,
  editorial: EditorialTemplate,
};

export function resolveTemplate(slug?: string | null) {
  return (slug && TEMPLATES[slug]) || TEMPLATES.reference;
}
