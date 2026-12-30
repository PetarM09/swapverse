import { formatMoney, parseDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { ItemImage } from '../../ui/ItemImage';
import type { ContentForm } from './form';

/** The card as it will be in the search; what is missing is a grey line. */
export function ListingPreview({ form }: { form: ContentForm }) {
  const value = parseDinars(form.value);
  const facts = [
    form.condition && sr.condition[form.condition],
    value && sr.common.about(formatMoney(value)),
  ].filter(Boolean);
  return (
    <div className="max-w-[320px] rounded-3xl bg-white p-3 shadow-float">
      <ItemImage photo={form.photos[0]} alt="" className="aspect-[6/5] rounded-xl" />
      <div className="px-1.5 pt-3.5 pb-2.5">
        {form.title.trim() ? (
          <p className="truncate font-semibold">{form.title}</p>
        ) : (
          <span className="my-1.5 block h-3.5 w-3/4 rounded-full bg-well" />
        )}
        {facts.length > 0 ? (
          <p className="num mt-0.5 truncate text-small text-mute">{facts.join(', ')}</p>
        ) : (
          <span className="mt-2.5 block h-3 w-1/2 rounded-full bg-well" />
        )}
      </div>
    </div>
  );
}
