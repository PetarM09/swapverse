import type { Matches } from '@swapverse/api';
import { sr } from '@swapverse/i18n';

const LEVELS = [
  ['EXCELLENT', 'excellent', 'bg-ti'],
  ['GOOD', 'good', 'bg-ti-bright'],
  ['WEAK', 'weak', 'bg-ctl'],
] as const;

/** How many fit and how well; the bars are compared with the largest number. */
export function MatchLevels({ matches }: { matches: Matches }) {
  const most = Math.max(1, matches.excellent, matches.good, matches.weak);
  return (
    <dl className="flex flex-col gap-3.5 text-ui">
      {LEVELS.map(([level, field, color]) => (
        <div key={level} className="grid grid-cols-[1fr_auto] gap-y-1.5">
          <dt>{sr.matches.level[level]}</dt>
          <dd className="num font-semibold">{matches[field]}</dd>
          <span className="col-span-2 h-1.5 overflow-hidden rounded-full bg-line" aria-hidden>
            <span
              className={`block h-full rounded-full transition-[width] duration-300 ${color}`}
              style={{ width: `${(100 * matches[field]) / most}%` }}
            />
          </span>
        </div>
      ))}
    </dl>
  );
}
