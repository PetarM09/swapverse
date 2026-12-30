import { formatDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { RemovableChip } from '../../ui/Chip';
import { pathTo, useCategories } from '../categories/categories';
import type { Filters } from './filters';

const text = sr.listings;

type ActiveFiltersProps = {
  filters: Filters;
  onChange: (patch: Partial<Filters>) => void;
  onClear: () => void;
};

function valueLabel({ minValue, maxValue }: Filters): string | null {
  if (minValue !== undefined && maxValue !== undefined) {
    return text.valueRange(formatDinars(minValue), formatDinars(maxValue));
  }
  if (minValue !== undefined) return text.valueAtLeast(formatDinars(minValue));
  return maxValue === undefined ? null : text.valueAtMost(formatDinars(maxValue));
}

/** What is on, each with its own way out. */
export function ActiveFilters({ filters, onChange, onClear }: ActiveFiltersProps) {
  const tree = useCategories();
  const { category, minCondition, maxKm, courier, postedWithin, offer, accepting } = filters;
  const value = valueLabel(filters);
  const active: [label: string, without: Partial<Filters>][] = [];
  if (category) {
    active.push([pathTo(tree, category).at(-1)?.name ?? category, { category: undefined }]);
  }
  if (minCondition) {
    active.push([text.orBetter(sr.condition[minCondition]), { minCondition: undefined }]);
  }
  if (value) active.push([value, { minValue: undefined, maxValue: undefined }]);
  if (maxKm) active.push([text.maxKm(maxKm), { maxKm: undefined }]);
  if (courier) active.push([text.byCourier, { courier: undefined }]);
  if (postedWithin) {
    active.push([
      postedWithin === 1 ? text.postedDay : text.postedWeek,
      { postedWithin: undefined },
    ]);
  }
  if (offer && accepting) active.push([sr.matches.acceptingShort, { accepting: undefined }]);
  if (active.length === 0) return null;
  return (
    <div className="mt-5 flex flex-wrap items-center gap-2">
      {active.map(([label, without]) => (
        <RemovableChip
          key={label}
          label={label}
          removeLabel={text.removeFilter(label)}
          onRemove={() => onChange(without)}
        />
      ))}
      <button
        type="button"
        onClick={onClear}
        className="ml-1 h-9 rounded-sm px-1 text-small font-medium text-ti hover:underline"
      >
        {text.clearFilters}
      </button>
    </div>
  );
}
