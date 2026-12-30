import { CaretLeftIcon } from '@phosphor-icons/react';
import { myListingsOptions, type Category } from '@swapverse/api';
import { CONDITIONS, formatDinars, parseDinars, tidyDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { useAccount } from '../../app/useAccount';
import { Checkbox } from '../../ui/Checkbox';
import { Chip } from '../../ui/Chip';
import { Select } from '../../ui/Select';
import { Slider } from '../../ui/Slider';
import { PlaceField, placeLabel } from '../account/PlaceField';
import { pathTo, useCategories } from '../categories/categories';
import type { Filters } from './filters';

const text = sr.listings;
const FARTHEST = 30;

type FilterFieldsProps = { filters: Filters; onChange: (patch: Partial<Filters>) => void };

/** Everything applies at once. The same fields are beside the list and in the dialog. */
export function FilterFields({ filters, onChange }: FilterFieldsProps) {
  const { account } = useAccount();
  const place = filters.near ? filters.nearName : account?.place && placeLabel(account.place);
  return (
    <div className="flex flex-col divide-y divide-line *:py-6 *:first:pt-0">
      {account && <OfferFilter filters={filters} onChange={onChange} />}
      <Section title={text.category}>
        <CategoryFilter slug={filters.category} onChange={(category) => onChange({ category })} />
      </Section>
      <Section title={text.minCondition}>
        <div className="flex flex-wrap gap-2">
          {CONDITIONS.map((condition) => (
            <Chip
              key={condition}
              selected={filters.minCondition === condition}
              onClick={() =>
                onChange({
                  minCondition: filters.minCondition === condition ? undefined : condition,
                })
              }
            >
              {sr.condition[condition]}
            </Chip>
          ))}
        </div>
      </Section>
      <Section title={text.value}>
        <div className="flex items-end gap-2">
          <ValueInput
            key={`from-${filters.minValue}`}
            label={text.valueFrom}
            value={filters.minValue}
            onChange={(minValue) => onChange({ minValue })}
          />
          <ValueInput
            key={`to-${filters.maxValue}`}
            label={text.valueTo}
            value={filters.maxValue}
            onChange={(maxValue) => onChange({ maxValue })}
          />
        </div>
      </Section>
      <Section title={text.distance}>
        <PlaceField
          key={filters.near ?? 'own'}
          label={text.near}
          value={
            filters.near && filters.nearName
              ? { id: filters.near, name: filters.nearName, city: filters.nearName }
              : (account?.place ?? null)
          }
          onChange={(next) =>
            onChange(
              next && next.id !== account?.place?.id
                ? { near: next.id, nearName: placeLabel(next) }
                : { near: undefined, nearName: undefined },
            )
          }
        />
        {place && (
          <div className="mt-5">
            <DistanceSlider
              key={filters.maxKm}
              value={filters.maxKm}
              onChange={(maxKm) => onChange({ maxKm })}
            />
          </div>
        )}
        <div className="mt-5 text-ui">
          <Checkbox
            label={place && filters.maxKm ? text.courier : text.courierOnly}
            checked={filters.courier ?? false}
            onChange={(event) => onChange({ courier: event.target.checked || undefined })}
          />
        </div>
      </Section>
      <Section title={text.posted}>
        <div className="flex flex-wrap gap-2">
          {(
            [
              [undefined, text.postedAny],
              [1, text.postedDay],
              [7, text.postedWeek],
            ] as const
          ).map(([days, label]) => (
            <Chip
              key={label}
              selected={filters.postedWithin === days}
              onClick={() => onChange({ postedWithin: days })}
            >
              {label}
            </Chip>
          ))}
        </div>
      </Section>
    </div>
  );
}

/** Compares everything with one of my listings; without any there is nothing to choose. */
function OfferFilter({ filters, onChange }: FilterFieldsProps) {
  const { data } = useQuery(myListingsOptions({ query: { status: ['ACTIVE'], size: 50 } }));
  if (!data?.items.length) return null;
  return (
    <Section title={sr.matches.offer}>
      <Select
        label={sr.matches.offer}
        hideLabel
        options={[
          { value: '', label: sr.matches.offerNothing },
          ...data.items.map(({ id, title }) => ({ value: String(id), label: title })),
        ]}
        value={String(filters.offer ?? '')}
        onChange={(id) =>
          onChange(
            id
              ? { offer: Number(id), sort: 'BEST' }
              : { offer: undefined, accepting: undefined, sort: undefined },
          )
        }
      />
      {filters.offer && (
        <div className="mt-4 text-ui">
          <Checkbox
            label={sr.matches.accepting}
            checked={filters.accepting ?? false}
            onChange={(event) => onChange({ accepting: event.target.checked || undefined })}
          />
        </div>
      )}
    </Section>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <fieldset className="min-w-0">
      <legend className="float-left mb-3.5 w-full text-ui font-semibold">{title}</legend>
      <div className="clear-both">{children}</div>
    </fieldset>
  );
}

/** One level at a time: where we are and what is below. */
function CategoryFilter({
  slug,
  onChange,
}: {
  slug: string | undefined;
  onChange: (slug: string | undefined) => void;
}) {
  const tree = useCategories();
  const path = slug ? pathTo(tree, slug) : [];
  const current = path.at(-1);
  const parent = path.at(-2);
  const open = current && current.children.length > 0 ? current : parent;
  const up = open === current ? parent : path.at(-3);
  const row = 'flex min-h-10 w-full items-center gap-2 rounded-md text-left text-ui';
  return (
    <div className="flex flex-col">
      {open && (
        <button
          type="button"
          onClick={() => onChange(up?.slug)}
          className={`${row} text-ink2 hover:text-ink`}
        >
          <CaretLeftIcon size={14} aria-hidden />
          {up?.name ?? text.allCategories}
        </button>
      )}
      {open && (
        <button
          type="button"
          aria-pressed={open === current}
          onClick={() => onChange(open.slug)}
          className={`${row} font-semibold ${open === current ? 'text-ti' : 'hover:underline'}`}
        >
          {open.name}
        </button>
      )}
      <div className={open ? 'border-l border-line pl-3.5' : ''}>
        {(open?.children ?? tree).map((category: Category) => (
          <button
            key={category.slug}
            type="button"
            aria-pressed={category.slug === slug}
            onClick={() => onChange(category.slug)}
            className={`${row} ${category.slug === slug ? 'font-semibold text-ti' : 'hover:underline'}`}
          >
            {category.name}
            <span className="num ml-auto text-small font-normal text-mute">
              {category.listings}
            </span>
          </button>
        ))}
      </div>
    </div>
  );
}

function ValueInput({
  label,
  value,
  onChange,
}: {
  label: string;
  value: number | undefined;
  onChange: (value: number | undefined) => void;
}) {
  const [typed, setTyped] = useState(value === undefined ? '' : formatDinars(value));
  const apply = () => {
    const next = parseDinars(typed) ?? undefined;
    if (next !== value) onChange(next);
  };
  return (
    <label className="min-w-0 flex-1 text-small">
      <span className="mb-1.5 block text-mute">{label}</span>
      <span className="flex h-11 items-center gap-1.5 rounded-lg px-3 text-ui ring-1 ring-edge ring-inset focus-within:ring-2 focus-within:ring-ti hover:ring-ctl">
        <input
          inputMode="numeric"
          value={typed}
          onChange={(event) => setTyped(tidyDinars(event.target.value))}
          onBlur={apply}
          onKeyDown={(event) => event.key === 'Enter' && apply()}
          className="num w-full min-w-0 bg-transparent outline-none"
        />
        <span className="text-small text-mute">{sr.common.din}</span>
      </span>
    </label>
  );
}

function DistanceSlider({
  value,
  onChange,
}: {
  value: number | undefined;
  onChange: (km: number | undefined) => void;
}) {
  const [km, setKm] = useState(value ?? FARTHEST);
  const describe = (current: number) =>
    current >= FARTHEST ? text.anyDistance : text.maxKm(current);
  return (
    <>
      <Slider
        label={text.distance}
        value={Math.min(km, FARTHEST)}
        min={1}
        max={FARTHEST}
        describe={describe}
        onChange={setKm}
        onCommit={(next) => onChange(next >= FARTHEST ? undefined : next)}
      />
      <p className="num mt-1 text-small text-mute">{describe(km)}</p>
    </>
  );
}
