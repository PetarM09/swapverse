import { PlusIcon, XIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { useState } from 'react';
import { IconButton } from '../../ui/IconButton';
import { Switch } from '../../ui/Switch';
import { useCategories, wantedRows } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';
import { CategoryPicker } from './CategoryPicker';
import { ConditionScale } from './ConditionScale';
import { FieldError } from './FieldError';
import type { Errors, WantsForm } from './form';

const text = sr.wizard.wants;

export type WantsFieldsProps = {
  form: WantsForm;
  onChange: (patch: Partial<WantsForm>) => void;
  errors: Errors;
};

/** Categories and condition of what is wanted in return. */
export function WantsFields({ form, onChange, errors }: WantsFieldsProps) {
  const [choosing, setChoosing] = useState(false);
  const rows = wantedRows(useCategories(), form.categories);
  return (
    <div className="flex flex-col gap-9">
      <section>
        <div className="mb-2.5 flex items-baseline justify-between gap-4">
          <h2 className="text-body font-semibold">{text.categories}</h2>
        </div>
        <div className="overflow-hidden rounded-2xl ring-1 ring-line ring-inset">
          <ul>
            {rows.map((row) => (
              <li
                key={row.slug}
                className="flex min-h-[68px] items-center gap-4 border-line py-2.5 pr-2.5 pl-4 not-first:border-t"
              >
                <CategoryIcon slug={row.slug} size={22} />
                <span className="min-w-0 flex-1 leading-snug">
                  <span className="block font-semibold">
                    {row.whole ? text.everyKind(row.name) : row.name}
                  </span>
                  <span className="mt-0.5 block text-small text-mute">{row.group}</span>
                </span>
                <IconButton
                  icon={XIcon}
                  label={text.remove(row.name)}
                  onClick={() =>
                    onChange({
                      categories: form.categories.filter(({ slug }) => !row.slugs.includes(slug)),
                    })
                  }
                />
              </li>
            ))}
            {rows.length === 0 && (
              <li className="px-4 py-5 leading-snug">
                <p className="font-semibold">{text.none}</p>
                <p className="mt-0.5 text-small text-mute">{text.noneHint}</p>
              </li>
            )}
          </ul>
          <button
            type="button"
            aria-haspopup="dialog"
            aria-invalid={errors.categories ? true : undefined}
            onClick={() => setChoosing(true)}
            className="flex h-14 w-full items-center gap-4 border-t border-line px-4 font-semibold text-ti hover:bg-ground"
          >
            <PlusIcon size={22} aria-hidden />
            {rows.length === 0 ? text.addFirst : text.add}
          </button>
          <div className="flex items-center gap-4 border-t border-line bg-ground px-4 py-4">
            <span className="flex-1 leading-snug">
              <span className="block text-ui font-semibold">{text.related}</span>
              <span className="mt-0.5 block text-small text-ink2">{text.relatedHint}</span>
            </span>
            <Switch
              label={text.related}
              checked={form.acceptRelated}
              onChange={(acceptRelated) => onChange({ acceptRelated })}
            />
          </div>
        </div>
        <FieldError>{errors.categories}</FieldError>
      </section>
      <ConditionScale
        value={form.minCondition}
        onChange={(minCondition) => onChange({ minCondition })}
      />
      <CategoryPicker
        open={choosing}
        onClose={() => setChoosing(false)}
        title={text.add}
        chosen={form.categories}
        onChange={(categories) => onChange({ categories })}
        multiple
      />
    </div>
  );
}
