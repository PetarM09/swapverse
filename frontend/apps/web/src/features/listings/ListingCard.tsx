import { ArrowsLeftRightIcon, HeartIcon } from '@phosphor-icons/react';
import type { ListingCard as Card } from '@swapverse/api';
import { formatDistance, formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { Link } from 'react-router';
import { IconButton } from '../../ui/IconButton';
import { ItemImage } from '../../ui/ItemImage';
import { useCategories, wantedRows } from '../categories/categories';

const text = sr.listings;

type ListingCardProps = { listing: Card; wished: boolean; onWish: (listing: Card) => void };

/** The whole card leads to the listing; only the heart does something else. */
export function ListingCard({ listing, wished, onWish }: ListingCardProps) {
  const { id, title, condition, valueMinor, distanceKm, photo } = listing;
  const facts = [
    sr.condition[condition],
    sr.common.about(formatMoney(valueMinor)),
    distanceKm === null ? null : formatDistance(distanceKm),
  ];
  return (
    <article className="group relative min-w-0">
      <ItemImage photo={photo} alt="" className="aspect-[6/5] rounded-xl sm:rounded-2xl" />
      <h3 className="mt-3 truncate text-ui font-semibold sm:text-body">
        <Link
          to={`/listings/${id}`}
          className="after:absolute after:inset-0 after:rounded-2xl group-hover:underline focus-visible:outline-none focus-visible:after:outline-2 focus-visible:after:outline-offset-2 focus-visible:after:outline-ti"
        >
          {title}
        </Link>
      </h3>
      <p className="num mt-0.5 text-note text-mute sm:truncate sm:text-small">
        {facts.filter(Boolean).join(', ')}
      </p>
      <Wants wants={listing.wants} />
      <IconButton
        icon={HeartIcon}
        weight={wished ? 'fill' : 'regular'}
        variant={wished ? 'selected' : 'white'}
        size="sm"
        label={wished ? text.inWishes(title) : text.addWish(title)}
        aria-pressed={wished}
        onClick={() => onWish(listing)}
        className="absolute! top-2 right-2 sm:top-3 sm:right-3"
      />
    </article>
  );
}

function Wants({ wants }: { wants: Card['wants'] }) {
  const rows = wantedRows(useCategories(), wants);
  const [first, second] = rows;
  if (!first) return null;
  const names =
    rows.length === 2 && second
      ? `${first.name} ${sr.common.or} ${second.name}`
      : rows.length > 2
        ? text.wantsMore(first.name, rows.length - 1)
        : first.name;
  return (
    <p className="mt-1.5 flex min-w-0 items-center gap-1.5 text-note text-ink2 sm:text-small">
      <ArrowsLeftRightIcon size={15} className="shrink-0 text-ti" aria-hidden />
      <span className="sr-only">{text.wants}: </span>
      <span className="truncate">{names}</span>
    </p>
  );
}
