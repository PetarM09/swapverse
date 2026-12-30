import {
  HandCoinsIcon,
  MapPinIcon,
  SealCheckIcon,
  TreeStructureIcon,
  type Icon,
} from '@phosphor-icons/react';
import type { Preferences } from '@swapverse/api';
import { formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { Card } from '../../ui/Card';
import { useCategories, wantedRows } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';

const text = sr.listings;

function cash({ maxPayMinor, maxReceiveMinor }: Preferences): string {
  const pay = maxPayMinor > 0 ? text.pays(formatMoney(maxPayMinor)) : text.noPay;
  const receive =
    maxReceiveMinor === null ? text.receivesAny : text.receives(formatMoney(maxReceiveMinor));
  return `${pay}, ${receive}`;
}

/** What the owner takes in return and under which conditions. */
export function OwnerWants({ wants, courier }: { wants: Preferences; courier: boolean }) {
  const rows = wantedRows(useCategories(), wants.categories);
  const conditions: [Icon, string][] = [
    [SealCheckIcon, text.preferredCondition(sr.condition[wants.minCondition])],
    ...(wants.acceptRelated ? [[TreeStructureIcon, text.related] as [Icon, string]] : []),
    [HandCoinsIcon, cash(wants)],
    [MapPinIcon, text.goes(wants.maxDistanceKm, courier)],
  ];
  return (
    <Card>
      <ul className="px-5 py-2.5">
        {rows.map((row) => (
          <li key={row.slug} className="flex min-h-11 items-center gap-3 font-semibold">
            <CategoryIcon slug={row.slug} size={21} />
            {row.whole ? sr.wizard.wants.everyKind(row.name) : row.name}
          </li>
        ))}
      </ul>
      <ul className="num flex flex-col gap-2.5 border-t border-line px-5 py-4 text-ui text-ink2">
        {conditions.map(([ConditionIcon, label]) => (
          <li key={label} className="flex items-start gap-3">
            <ConditionIcon size={19} className="mt-0.5 shrink-0" aria-hidden />
            {label}
          </li>
        ))}
      </ul>
    </Card>
  );
}
