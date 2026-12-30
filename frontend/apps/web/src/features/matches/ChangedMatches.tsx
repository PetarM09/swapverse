import { getMatchesOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { toPreview, type ContentForm, type WantsForm } from '../listing-form/form';
import { MatchList } from './MatchList';
import { useMatchPreview } from './useMatchPreview';

const text = sr.matches;

/** Screen 39: what a change of the preferences would bring, beside what fits now. */
export function ChangedMatches({
  id,
  form,
  content,
}: {
  id: number;
  form: WantsForm;
  content: ContentForm;
}) {
  const { data: before } = useQuery(getMatchesOptions({ path: { id }, query: { size: 0 } }));
  const { data: after } = useMatchPreview(id, toPreview(form, content, true), 5);
  if (!before || !after || form.categories.length === 0) return null;
  return (
    <section className="mb-9" aria-live="polite">
      <h2 className="text-small text-mute">{text.afterChange}</h2>
      <p className="num mt-1 flex items-baseline gap-3">
        <span className="t-64">{after.total}</span>
        <span className="text-ui text-ink2">
          {text.before(after.total)} {before.total}
        </span>
      </p>
      {after.total === 0 ? (
        <p className="mt-2 text-ui leading-relaxed text-ink2">{text.none}</p>
      ) : (
        <div className="mt-4 border-y border-line">
          <MatchList matches={after.best} />
        </div>
      )}
    </section>
  );
}
