import { CaretDownIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { useId, useState } from 'react';
import { TextArea } from '../../ui/TextArea';
import { TextField } from '../../ui/TextField';
import { pathTo, useCategories } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';
import { CategoryPicker } from './CategoryPicker';
import { FieldError } from './FieldError';
import type { ContentForm, Errors } from './form';
import { PhotosField } from './PhotosField';

const text = sr.wizard.item;

export type ContentFieldsProps = {
  form: ContentForm;
  onChange: (update: (form: ContentForm) => ContentForm) => void;
  errors: Errors;
};

type ItemFieldsProps = ContentFieldsProps & { listingId: () => Promise<number> };

/** Photos, title, category and description. */
export function ItemFields({ form, onChange, errors, listingId }: ItemFieldsProps) {
  const set = (patch: Partial<ContentForm>) => onChange((current) => ({ ...current, ...patch }));
  return (
    <div className="flex flex-col gap-6">
      <PhotosField
        photos={form.photos}
        onChange={(update) =>
          onChange((current) => ({ ...current, photos: update(current.photos) }))
        }
        listingId={listingId}
        error={errors.photos}
      />
      <TextField
        label={text.name}
        value={form.title}
        maxLength={70}
        onChange={(event) => set({ title: event.target.value })}
        error={errors.title}
        trailing={
          <span className="num text-note text-mute" aria-hidden>
            {text.counter(form.title.length, 70)}
          </span>
        }
      />
      <CategoryField form={form} onChange={onChange} errors={errors} />
      <TextArea
        label={text.description}
        note={text.counter(form.description.length, 2000)}
        rows={5}
        maxLength={2000}
        value={form.description}
        onChange={(event) => set({ description: event.target.value })}
        error={errors.description}
      />
    </div>
  );
}

function CategoryField({ form, onChange, errors }: ContentFieldsProps) {
  const id = useId();
  const [open, setOpen] = useState(false);
  const tree = useCategories();
  const chosen = form.category.at(-1);
  const border = errors.category ? 'ring-2 ring-tom' : 'ring-1 ring-edge hover:ring-ctl';
  return (
    <div>
      <span id={`${id}-label`} className="mb-1.5 block text-small font-medium">
        {text.category}
      </span>
      <button
        id={id}
        type="button"
        aria-haspopup="dialog"
        aria-labelledby={`${id}-label ${id}`}
        aria-invalid={errors.category ? true : undefined}
        onClick={() => setOpen(true)}
        className={`flex h-12 w-full items-center gap-2.5 rounded-lg bg-white px-3.5 text-left text-ui ring-inset ${border}`}
      >
        {chosen && <CategoryIcon slug={chosen.slug} />}
        <span className={`flex-1 truncate ${chosen ? '' : 'text-mute'}`}>
          {chosen?.name ?? text.chooseCategory}
        </span>
        <CaretDownIcon size={15} className="text-mute" aria-hidden />
      </button>
      {errors.category ? (
        <FieldError>{errors.category}</FieldError>
      ) : (
        chosen && (
          <p className="mt-1.5 text-small text-mute">
            {form.category
              .slice(0, -1)
              .map(({ name }) => name)
              .join(', ')}
          </p>
        )
      )}
      <CategoryPicker
        open={open}
        onClose={() => setOpen(false)}
        title={text.chooseCategory}
        chosen={chosen ? [chosen] : []}
        onChange={([category]) =>
          category &&
          onChange((current) => ({
            ...current,
            category: pathTo(tree, category.slug).map(({ slug, name }) => ({
              slug,
              name,
            })),
          }))
        }
      />
    </div>
  );
}
