import { sr } from '@swapverse/i18n';
import { toPreview, type ContentForm, type WantsForm } from '../listing-form/form';
import { MatchLevels } from './MatchLevels';
import { useMatchPreview } from './useMatchPreview';

const text = sr.matches;

type WantsMatchesProps = { id: number | undefined; content: ContentForm; wants: WantsForm };

/** Screen 32: before the limits are chosen. Without an answer there is nothing to show. */
export function WantsMatches({ id, content, wants }: WantsMatchesProps) {
  const { data } = useMatchPreview(id, toPreview(wants, content, false));
  if (!data || wants.categories.length === 0) return null;
  return (
    <section className="mb-9" aria-live="polite">
      <h2 className="text-small text-mute">{text.now}</h2>
      <p className="num mt-1 t-64">{data.total}</p>
      <p className="mt-1 mb-7 max-w-[300px] text-ui leading-relaxed text-ink2">
        {data.total > 0 ? text.nowText(data.total) : text.none}
      </p>
      {data.total > 0 && <MatchLevels matches={data} />}
    </section>
  );
}

/** Screen 33: what is left once the limits are on. */
export function TermsMatches({ id, content, wants }: WantsMatchesProps) {
  const { data: all } = useMatchPreview(id, toPreview(wants, content, false));
  const { data: left } = useMatchPreview(id, toPreview(wants, content, true));
  if (!all || !left) return null;
  return (
    <section className="mb-9" aria-live="polite">
      <p className="num t-64">{left.total}</p>
      <p className="mt-1 text-ui leading-relaxed text-ink2">{text.left(all.total)}</p>
      <dl className="num mt-6 divide-y divide-line border-y border-line text-ui">
        {[
          [text.within(wants.maxDistanceKm), left.total - left.byCourier],
          ...(content.courier ? [[text.byCourier, left.byCourier]] : []),
        ].map(([label, count]) => (
          <div key={label} className="flex justify-between gap-4 py-3">
            <dt className="text-ink2">{label}</dt>
            <dd className="font-semibold">{count}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}

/** One line for smaller screens, where there is no room beside the form. */
export function MatchLine({ id, content, wants, limits }: WantsMatchesProps & { limits: boolean }) {
  const { data } = useMatchPreview(id, toPreview(wants, content, limits));
  if (!data || wants.categories.length === 0) return null;
  return (
    <p className="num mt-8 text-ui font-semibold xl:hidden" aria-live="polite">
      {data.total > 0 ? text.fits(data.total) : text.none}
    </p>
  );
}
