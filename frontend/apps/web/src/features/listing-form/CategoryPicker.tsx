import { CaretDownIcon, MagnifyingGlassIcon } from '@phosphor-icons/react';
import type { Category, CategoryName } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useState } from 'react';
import { Button } from '../../ui/Button';
import { Chip } from '../../ui/Chip';
import { Dialog } from '../../ui/Dialog';
import { plainText, useCategories } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';

const text = sr.wizard.picker;

type CategoryPickerProps = {
  open: boolean;
  onClose: () => void;
  title: string;
  chosen: CategoryName[];
  onChange: (chosen: CategoryName[]) => void;
  /** Otherwise the first click also closes the dialog. */
  multiple?: boolean;
};

/** Everything that matches: a kind stays whole when its name or the name of its group matches. */
function search(tree: Category[], query: string): Category[] {
  const words = plainText(query).split(/\s+/).filter(Boolean);
  if (words.length === 0) return tree;
  const matches = (...names: string[]) => {
    const all = plainText(names.join(' '));
    return words.every((word) => all.includes(word));
  };
  return tree
    .map((group) => ({
      ...group,
      children: group.children
        .map((kind) => ({
          ...kind,
          children: kind.children.filter(({ name }) => matches(group.name, kind.name, name)),
        }))
        .filter((kind) => kind.children.length > 0),
    }))
    .filter((group) => group.children.length > 0);
}

/** Only precise categories can be chosen; a whole kind is all of them. */
export function CategoryPicker(props: CategoryPickerProps) {
  return (
    <Dialog open={props.open} onClose={props.onClose} title={props.title}>
      <Content {...props} />
    </Dialog>
  );
}

function Content({ onClose, chosen, onChange, multiple = false }: CategoryPickerProps) {
  const [query, setQuery] = useState('');
  const groups = search(useCategories(), query);
  const slugs = new Set(chosen.map(({ slug }) => slug));

  function toggle(category: Category) {
    if (!multiple) {
      onChange([category]);
      onClose();
    } else if (slugs.has(category.slug)) {
      onChange(chosen.filter(({ slug }) => slug !== category.slug));
    } else {
      onChange([...chosen, { slug: category.slug, name: category.name }]);
    }
  }

  function chooseAll(kind: Category) {
    const added = kind.children.filter(({ slug }) => !slugs.has(slug));
    onChange([...chosen, ...added.map(({ slug, name }) => ({ slug, name }))]);
  }

  return (
    <>
      <div className="mt-5 flex h-12 shrink-0 items-center gap-2.5 rounded-lg px-3.5 ring-1 ring-edge ring-inset focus-within:ring-2 focus-within:ring-ti">
        <MagnifyingGlassIcon size={19} className="text-mute" aria-hidden />
        <input
          type="search"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          aria-label={text.search}
          placeholder={text.placeholder}
          className="h-full min-w-0 flex-1 bg-transparent text-ui outline-none placeholder:text-mute"
        />
      </div>
      <div className="mt-3 h-[52dvh] shrink-0 divide-y divide-line overflow-y-auto sm:h-[420px]">
        {groups.map((group) => (
          <details
            key={`${group.slug}-${query.trim() !== ''}`}
            open={query.trim() !== '' || group.children.some(contains(slugs))}
            className="group"
          >
            <summary className="flex h-14 cursor-pointer list-none items-center gap-3 rounded-lg px-1 font-semibold hover:bg-ground [&::-webkit-details-marker]:hidden">
              <CategoryIcon slug={group.slug} size={22} />
              {group.name}
              <CaretDownIcon
                size={16}
                className="mr-2 ml-auto text-mute transition-transform group-open:rotate-180"
                aria-hidden
              />
            </summary>
            <div className="px-1 pb-5">
              {group.children.map((kind) => (
                <div key={kind.slug} className="mt-3">
                  <div className="mb-2 flex min-h-6 items-center justify-between gap-3 text-small text-mute">
                    {kind.name}
                    {multiple && kind.children.some(({ slug }) => !slugs.has(slug)) && (
                      <button
                        type="button"
                        aria-label={`${text.all}: ${kind.name}`}
                        onClick={() => chooseAll(kind)}
                        className="rounded-xs font-medium text-ti hover:underline"
                      >
                        {text.all}
                      </button>
                    )}
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {kind.children.map((category) => (
                      <Chip
                        key={category.slug}
                        selected={slugs.has(category.slug)}
                        onClick={() => toggle(category)}
                      >
                        {category.name}
                      </Chip>
                    ))}
                  </div>
                </div>
              ))}
            </div>
          </details>
        ))}
        {groups.length === 0 && (
          <div className="py-10 text-center">
            <p className="font-semibold">{text.none(query.trim())}</p>
            <p className="mt-1 text-small text-mute">{text.noneHint}</p>
          </div>
        )}
      </div>
      {multiple && (
        <div className="mt-5 flex items-center justify-between gap-4">
          <span className="num text-ui text-ink2" aria-live="polite">
            {text.chosen(chosen.length)}
          </span>
          <Button size="lg" onClick={onClose}>
            {text.done}
          </Button>
        </div>
      )}
    </>
  );
}

const contains = (slugs: Set<string>) => (kind: Category) =>
  kind.children.some(({ slug }) => slugs.has(slug));
