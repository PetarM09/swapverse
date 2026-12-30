import { getMatchesOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { Card } from '../../ui/Card';
import { ItemImage } from '../../ui/ItemImage';
import { MatchLevels } from './MatchLevels';

const text = sr.matches;

/** Screen 36: what fits a published listing now. */
export function ListingMatches({ listingId }: { listingId: number }) {
  const { data } = useQuery(getMatchesOptions({ path: { id: listingId }, query: { size: 4 } }));
  if (!data) return null;
  return (
    <Card className="p-5 lg:p-6 xl:col-span-2">
      <div className="flex items-center justify-between gap-4">
        <h2 className="num text-lead font-semibold">{text.fits(data.total)}</h2>
        {data.total > 0 && (
          <Link
            to={`/listings?offer=${listingId}&sort=BEST`}
            className="shrink-0 rounded-xs text-ui font-medium text-ti hover:underline"
          >
            {text.seeAll}
          </Link>
        )}
      </div>
      {data.total === 0 ? (
        <p className="mt-2 text-ui leading-relaxed text-ink2">{text.noneOnMyListing}</p>
      ) : (
        <div className="mt-5 grid items-center gap-x-10 gap-y-6 sm:grid-cols-2">
          <MatchLevels matches={data} />
          <ul className="grid grid-cols-4 gap-2.5">
            {data.best.map(({ listing }) => (
              <li key={listing.id}>
                <Link to={`/listings/${listing.id}`} className="block rounded-lg">
                  <ItemImage
                    photo={listing.photo}
                    alt={listing.title}
                    className="aspect-square rounded-lg"
                  />
                </Link>
              </li>
            ))}
          </ul>
        </div>
      )}
    </Card>
  );
}
