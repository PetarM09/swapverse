import { getMyListingOptions, type MyListing } from '@swapverse/api';
import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { useParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { NotFoundPage } from '../../app/NotFoundPage';
import { statusOf } from '../../app/queryClient';
import { ErrorState } from '../../ui/ErrorState';
import { Loading, Skeleton } from '../../ui/Skeleton';

/** Loads the listing from the address for the pages about one of my listings. */
export function OwnListing({ children }: { children: (listing: MyListing) => ReactNode }) {
  const id = Number(useParams().id);
  const { data, error, refetch } = useQuery({
    ...getMyListingOptions({ path: { id } }),
    enabled: Number.isInteger(id),
  });
  if (!Number.isInteger(id) || statusOf(error) === 404) return <NotFoundPage />;
  if (data) return children(data);
  return (
    <div className={`${content} pt-8 lg:pt-12`}>
      {error ? (
        <ErrorState onRetry={() => void refetch()} />
      ) : (
        <Loading>
          <Skeleton className="h-10 w-80 max-w-full" />
          <Skeleton className="mt-8 h-80 rounded-3xl" />
        </Loading>
      )}
    </div>
  );
}
