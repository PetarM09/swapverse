import { TrashIcon } from '@phosphor-icons/react';
import { deleteWishMutation, myWishesOptions, type Wish } from '@swapverse/api';
import { formatDistance, formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { content } from '../../app/layouts/content';
import { refresh } from '../../app/queryClient';
import { usePageTitle } from '../../app/usePageTitle';
import nothing from '../../assets/objects/fotoaparat.webp';
import { LinkButton } from '../../ui/Button';
import { EmptyState } from '../../ui/EmptyState';
import { ErrorState } from '../../ui/ErrorState';
import { IconButton } from '../../ui/IconButton';
import { ItemImage } from '../../ui/ItemImage';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { say, sayError } from '../../ui/toast';

const text = sr.wishes;

/** Screen 42 */
export function WishesPage() {
  usePageTitle(text.title);
  const { data, isError, refetch } = useQuery(myWishesOptions());
  return (
    <div className={`${content} pt-8 lg:pt-12`}>
      <h1 className="t-32 lg:t-48">{text.title}</h1>
      {data?.length !== 0 && (
        <p className="mt-3 max-w-[640px] text-ui leading-relaxed text-ink2 lg:text-body">
          {text.text}
        </p>
      )}
      <div className="mt-8">
        {isError ? (
          <ErrorState onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading>
            {Array.from({ length: 4 }, (_, i) => (
              <Skeleton key={i} className="mb-3 h-24 rounded-2xl" />
            ))}
          </Loading>
        ) : data.length === 0 ? (
          <EmptyState title={text.noneTitle} text={text.noneText} image={nothing}>
            <LinkButton to="/listings" size="lg">
              {text.browse}
            </LinkButton>
          </EmptyState>
        ) : (
          <ul className="divide-y divide-line border-y border-line">
            {data.map((wish) => (
              <WishRow key={`${wish.listingId}-${wish.wanted.id}`} wish={wish} />
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}

function WishRow({ wish: { wanted, listingId, listingTitle, state } }: { wish: Wish }) {
  const remove = useMutation({
    ...deleteWishMutation(),
    onSuccess: () => say(text.removed),
    onError: () => sayError(sr.common.unexpectedError),
    onSettled: () => refresh('myWishes', 'wishOptions', 'getMatches'),
  });
  const gone = state === 'GONE';
  const facts = [
    sr.common.about(formatMoney(wanted.valueMinor)),
    wanted.ownerFirstName,
    wanted.distanceKm === null ? null : formatDistance(wanted.distanceKm),
  ];
  return (
    <li className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-2 py-4 lg:grid-cols-[auto_minmax(0,1.3fr)_minmax(0,1fr)_140px_auto] lg:gap-x-8 lg:py-5">
      <ItemImage
        photo={wanted.photo}
        alt=""
        className={`h-20 w-24 rounded-xl lg:h-24 lg:w-32 ${gone ? 'opacity-55' : ''}`}
      />
      <div className="min-w-0">
        <p className="truncate font-semibold lg:text-lead">
          {gone ? (
            wanted.title
          ) : (
            <Link to={`/listings/${wanted.id}`} className="rounded-xs hover:underline">
              {wanted.title}
            </Link>
          )}
        </p>
        <p className="num mt-0.5 truncate text-small text-mute">
          {facts.filter(Boolean).join(', ')}
        </p>
      </div>
      <p className="col-start-2 min-w-0 text-small text-mute lg:col-start-3">
        {text.forMine}
        <Link
          to={`/my/listings/${listingId}`}
          className="ml-1.5 rounded-xs font-medium text-ink hover:underline lg:ml-0 lg:block lg:text-ui"
        >
          {listingTitle || text.draftWithoutTitle}
        </Link>
      </p>
      <p className="col-start-2 flex items-center gap-2 text-small text-ink2 lg:col-start-4 lg:text-ui">
        <span className={`size-2 rounded-full ${state === 'WAITING' ? 'bg-ti' : 'bg-ctl'}`} />
        {text.state[state]}
      </p>
      <IconButton
        icon={TrashIcon}
        label={text.remove(wanted.title)}
        disabled={remove.isPending}
        onClick={() => remove.mutate({ path: { id: listingId, wantedId: wanted.id } })}
        className="col-start-3 row-start-1 lg:col-start-5"
      />
    </li>
  );
}
