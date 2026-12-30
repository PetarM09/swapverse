import type { Condition } from '@swapverse/api';
import { alsoOffered, CONDITIONS } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';

const text = sr.wizard.wants;

/** The chosen condition, everything better than it, and the one below that is offered too. */
export function ConditionScale({
  value,
  onChange,
}: {
  value: Condition;
  onChange: (condition: Condition) => void;
}) {
  const chosen = CONDITIONS.indexOf(value);
  const also = alsoOffered(value);
  const look = (condition: Condition, i: number) => {
    if (i === chosen) return 'bg-ti font-semibold text-white';
    if (i < chosen) return 'bg-ti-soft text-ti-dark';
    return condition === also ? 'bg-white text-ink' : 'bg-white text-mute';
  };
  return (
    <fieldset>
      <legend className="float-left mb-3 text-body font-semibold">{text.condition}</legend>
      <span className="float-right pt-0.5 text-small text-mute">{text.conditionHint}</span>
      <div className="clear-both grid grid-cols-5 overflow-hidden rounded-xl ring-1 ring-edge max-sm:grid-cols-1">
        {CONDITIONS.map((condition, i) => (
          <label
            key={condition}
            className={`flex h-12 cursor-pointer items-center justify-center border-line text-small transition-colors duration-120 not-first:border-l has-focus-visible:outline-2 has-focus-visible:-outline-offset-2 has-focus-visible:outline-ti max-sm:justify-start max-sm:px-4 max-sm:not-first:border-t max-sm:not-first:border-l-0 sm:h-13 sm:text-ui ${look(condition, i)}`}
          >
            <input
              type="radio"
              name="minCondition"
              checked={i === chosen}
              onChange={() => onChange(condition)}
              className="sr-only"
            />
            {sr.condition[condition]}
          </label>
        ))}
      </div>
      <div className="mt-2 hidden grid-cols-5 text-note sm:grid" aria-hidden>
        <span
          className="border-t-2 border-ti pt-2 text-ti-dark"
          style={{ gridColumn: `span ${chosen + 1}` }}
        >
          {text.fits}
        </span>
        {also && (
          <span className="ml-1 border-t-2 border-dashed border-ti-mid pt-2 leading-snug text-ink2">
            {text.also}
          </span>
        )}
      </div>
      <p className="mt-3 text-small leading-relaxed text-ink2" aria-live="polite">
        {text.conditionText[value]}
      </p>
    </fieldset>
  );
}
