import type { ListingCard as Card } from '@swapverse/api';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { signInPath } from '../../app/returnTo';
import { useAccount } from '../../app/useAccount';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { useWishedIds } from '../wishes/useWishedIds';
import { WishDialog } from '../wishes/WishDialog';
import { ListingCard } from './ListingCard';

const columns = {
  /** Next to the filters */
  narrow: 'grid-cols-2 sm:grid-cols-3',
  wide: 'grid-cols-2 sm:grid-cols-3 xl:grid-cols-4',
};

type GridProps = { width?: keyof typeof columns };

const grid = 'grid gap-x-3.5 gap-y-8 sm:gap-x-5 sm:gap-y-10';

export function ListingGrid({ listings, width = 'wide' }: GridProps & { listings: Card[] }) {
  const { account } = useAccount();
  const navigate = useNavigate();
  const wished = useWishedIds();
  const [wanted, setWanted] = useState<Card | null>(null);
  // A guest signs in first and then continues on the listing.
  const wish = (listing: Card) =>
    account ? setWanted(listing) : void navigate(signInPath(`/listings/${listing.id}?wish=1`));

  return (
    <>
      <div className={`${grid} ${columns[width]}`}>
        {listings.map((listing) => (
          <ListingCard
            key={listing.id}
            listing={listing}
            wished={wished.has(listing.id)}
            onWish={wish}
          />
        ))}
      </div>
      <WishDialog wanted={wanted} onClose={() => setWanted(null)} />
    </>
  );
}

/** Screen 71 */
export function ListingGridLoading({ width = 'wide', count = 12 }: GridProps & { count?: number }) {
  return (
    <Loading>
      <div className={`${grid} ${columns[width]}`}>
        {Array.from({ length: count }, (_, i) => (
          <div key={i}>
            <Skeleton className="aspect-[6/5] rounded-2xl" />
            <Skeleton className="mt-4 h-4 w-4/5" />
            <Skeleton className="mt-2.5 h-3.5 w-3/5" />
          </div>
        ))}
      </div>
    </Loading>
  );
}
