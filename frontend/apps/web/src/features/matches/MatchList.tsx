import type { Match } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { Link } from 'react-router';
import { ItemImage } from '../../ui/ItemImage';

const text = sr.matches;
const TONES = {
  EXCELLENT: 'bg-ti-soft text-ti',
  GOOD: 'bg-ground text-ink',
  WEAK: 'bg-ground text-mute',
} as const;

const why = ({ reasons }: Match) =>
  reasons.length > 1 ? text.bothReasons : reasons[0] && text.reason[reasons[0]];

/** The best ones with the reason for each. */
export function MatchList({ matches }: { matches: Match[] }) {
  return (
    <ul className="divide-y divide-line">
      {matches.map((match) => (
        <li key={match.listing.id} className="flex items-center gap-3.5 py-3">
          <ItemImage photo={match.listing.photo} alt="" className="size-14 shrink-0 rounded-lg" />
          <div className="min-w-0 flex-1 leading-snug">
            <Link
              to={`/listings/${match.listing.id}`}
              className="block truncate rounded-xs text-ui font-semibold hover:underline"
            >
              {match.listing.title}
            </Link>
            <span className="mt-0.5 block text-small text-mute">{why(match)}</span>
          </div>
          <span className={`rounded-md px-2.5 py-1 text-note font-semibold ${TONES[match.level]}`}>
            {text.level[match.level]}
          </span>
        </li>
      ))}
    </ul>
  );
}
