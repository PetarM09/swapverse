import { getValueRangeOptions } from '@swapverse/api';
import { CONDITIONS, formatDinars, parseDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { FieldError } from './FieldError';
import type { ContentFieldsProps } from './ItemFields';
import { MoneyField } from './MoneyField';

const text = sr.wizard.value;

/** Condition and the estimated value. */
export function ValueFields({ form, onChange, errors }: ContentFieldsProps) {
  return (
    <div className="flex flex-col gap-8">
      <fieldset>
        <legend className="mb-2.5 text-small font-medium">{text.condition}</legend>
        <div className="overflow-hidden rounded-2xl ring-1 ring-line ring-inset">
          {CONDITIONS.map((condition) => (
            <label
              key={condition}
              className="flex cursor-pointer items-center gap-4 border-line px-4 py-3.5 not-first:border-t hover:bg-ground has-checked:bg-ti-soft has-focus-visible:outline-2 has-focus-visible:-outline-offset-2 has-focus-visible:outline-ti"
            >
              <input
                type="radio"
                name="condition"
                checked={form.condition === condition}
                aria-invalid={errors.condition ? true : undefined}
                onChange={() => onChange((current) => ({ ...current, condition }))}
                className="size-5 shrink-0 appearance-none rounded-full bg-white ring-[1.5px] ring-ctl ring-inset checked:ring-[6px] checked:ring-ti focus-visible:outline-none"
              />
              <span className="leading-snug">
                <span className="block text-ui font-semibold">{sr.condition[condition]}</span>
                <span className="mt-0.5 block text-small text-ink2">
                  {sr.conditionHint[condition]}
                </span>
              </span>
            </label>
          ))}
        </div>
        <FieldError>{errors.condition}</FieldError>
      </fieldset>
      <div>
        <MoneyField
          label={text.worth}
          value={form.value}
          onChange={(value) => onChange((current) => ({ ...current, value }))}
          error={errors.valueMinor}
          className="sm:max-w-[320px]"
        />
        <SimilarValues category={form.category.at(-1)?.slug} value={parseDinars(form.value)} />
        <p className="mt-4 text-small leading-relaxed text-mute">{text.note}</p>
      </div>
    </div>
  );
}

/** Where the middle half of similar listings is. Not shown when there are too few of them. */
function SimilarValues({
  category,
  value,
}: {
  category: string | undefined;
  value: number | null;
}) {
  const { data } = useQuery({
    ...getValueRangeOptions({ query: { category: category ?? '' } }),
    enabled: category !== undefined,
  });
  if (!data || data.minMinor === null || data.maxMinor === null) return null;
  const { minMinor, maxMinor } = data;
  const low = data.lowMinor ?? minMinor;
  const high = data.highMinor ?? maxMinor;
  const place = (minor: number) =>
    maxMinor === minMinor
      ? 50
      : Math.min(100, Math.max(0, ((minor - minMinor) / (maxMinor - minMinor)) * 100));
  return (
    <div className="mt-5 rounded-2xl p-5 ring-1 ring-line ring-inset">
      <p className="text-small text-mute">{text.similar}</p>
      <p className="num mt-1 text-ui font-semibold">
        {text.range(formatDinars(low), formatDinars(high))}
      </p>
      <div className="relative mt-5 h-1 rounded-full bg-track" aria-hidden>
        <span
          className="absolute inset-y-0 rounded-full bg-ti-mid"
          style={{ left: `${place(low)}%`, right: `${100 - place(high)}%` }}
        />
        {value !== null && value > 0 && (
          <span
            className="absolute top-1/2 h-5 w-1 -translate-1/2 rounded-full bg-ink"
            style={{ left: `${place(value)}%` }}
          />
        )}
      </div>
      <div className="num mt-3 flex justify-between text-small text-mute" aria-hidden>
        <span>{formatDinars(minMinor)}</span>
        <span>{formatDinars(maxMinor)}</span>
      </div>
    </div>
  );
}
