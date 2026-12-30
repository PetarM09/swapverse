import { HeartIcon, PackageIcon, ShareNetworkIcon } from '@phosphor-icons/react';
import { getListingOptions, type Listing } from '@swapverse/api';
import { formatDate, formatDistance, formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { useNavigate, useParams, useSearchParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { NotFoundPage } from '../../app/NotFoundPage';
import { statusOf } from '../../app/queryClient';
import { signInPath } from '../../app/returnTo';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import { Avatar } from '../../ui/Avatar';
import { Breadcrumbs } from '../../ui/Breadcrumbs';
import { Button, LinkButton } from '../../ui/Button';
import { ErrorState } from '../../ui/ErrorState';
import { IconButton } from '../../ui/IconButton';
import { Ring } from '../../ui/Ring';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { say } from '../../ui/toast';
import { placeLabel } from '../account/PlaceField';
import { useWishedIds } from '../wishes/useWishedIds';
import { WishDialog } from '../wishes/WishDialog';
import { Gallery } from './Gallery';
import { OwnerWants } from './OwnerWants';

const text = sr.listings;

/** Screens 07 and 94 */
export function ListingPage() {
  const id = Number(useParams().id);
  const { data, error, refetch } = useQuery({
    ...getListingOptions({ path: { id } }),
    enabled: Number.isInteger(id),
  });
  usePageTitle(data?.title);
  if (!Number.isInteger(id) || statusOf(error) === 404) return <NotFoundPage />;
  if (error) {
    return (
      <div className={`${content} pt-8`}>
        <ErrorState onRetry={() => void refetch()} />
      </div>
    );
  }
  return data ? <Details listing={data} /> : <DetailsLoading />;
}

const columns = `${content} lg:grid lg:grid-rows-[auto_1fr] lg:grid-cols-[minmax(0,1fr)_400px] lg:gap-10 xl:grid-cols-[minmax(0,1fr)_480px] xl:gap-14`;

function DetailsLoading() {
  return (
    <Loading>
      <div className={`${columns} pt-6 lg:pt-20`}>
        <Skeleton className="aspect-[4/3] rounded-3xl" />
        <div>
          <Skeleton className="mt-6 h-10 w-4/5 lg:mt-0" />
          <Skeleton className="mt-4 h-5 w-2/5" />
          <Skeleton className="mt-8 h-60 rounded-3xl" />
        </div>
      </div>
    </Loading>
  );
}

function Details({ listing }: { listing: Listing }) {
  const { id, title, category, owner, place, distanceKm } = listing;
  const { account } = useAccount();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const wished = useWishedIds().has(id);
  const mine = account?.id === owner.id;
  // The dialog is a part of the address, so a guest gets it right after signing in.
  const choosing = Boolean(account) && !mine && params.has('wish');
  const wish = () =>
    account
      ? setParams({ wish: '1' }, { replace: true, preventScrollReset: true })
      : void navigate(signInPath(`/listings/${id}?wish=1`));

  const wishButton = mine ? (
    <LinkButton to={`/my/listings/${id}`} size="lg" className="flex-1">
      {text.openMine}
    </LinkButton>
  ) : (
    <Button
      size="lg"
      variant={wished ? 'outline' : 'primary'}
      icon={HeartIcon}
      onClick={wish}
      className="flex-1"
    >
      {wished ? sr.wishes.dialog.wished : text.wish}
    </Button>
  );

  return (
    <>
      <div className={`${content} pt-5 pb-5 lg:pt-8`}>
        <Breadcrumbs
          items={[
            ...category.map(({ slug, name }) => ({
              label: name,
              to: `/categories/${slug}`,
            })),
            { label: title },
          ]}
        />
      </div>
      <div className={columns}>
        <Gallery photos={listing.photos} title={title} />
        <div className="lg:row-span-2">
          <div className="mt-6 flex flex-wrap gap-2 lg:mt-0">
            <Tag tone="mint">{sr.condition[listing.condition]}</Tag>
            {listing.courier && (
              <Tag>
                <PackageIcon size={16} aria-hidden />
                {text.canCourier}
              </Tag>
            )}
          </div>
          <h1 className="t-28 mt-3.5 break-words lg:t-40">{title}</h1>
          <p className="num mt-2.5 text-lead">{text.worth(formatMoney(listing.valueMinor))}</p>
          <div className="mt-6 flex items-center gap-3.5 border-y border-line py-5">
            <Avatar person={owner} you={mine} className="size-12 text-ui" />
            <div className="leading-snug">
              <p className="font-semibold">
                {mine ? text.yours : `${owner.firstName} ${owner.lastName}`}
              </p>
              <p className="num mt-0.5 text-small text-mute">
                {placeLabel(place)}
                {distanceKm !== null && !mine && `, ${formatDistance(distanceKm)}`}
              </p>
            </div>
          </div>
          <h2 className="mt-6 mb-3.5 text-lead font-semibold">
            {text.ownerWants(owner.firstName)}
          </h2>
          <OwnerWants wants={listing.wants} courier={listing.courier} />
          <section className={`mt-5 rounded-3xl bg-ti-soft p-6 ${mine ? 'max-lg:hidden' : ''}`}>
            {!mine && (
              <>
                <div className="flex items-center gap-4">
                  <Ring parts={[true, false, true, true]} size={48} width={9} />
                  <h2 className="text-lead leading-snug font-semibold">
                    {text.circleTitle(owner.firstName)}
                  </h2>
                </div>
                <p className="mt-3.5 text-ui leading-relaxed text-ink2">{text.circleText}</p>
              </>
            )}
            <div className={`hidden gap-2.5 lg:flex ${mine ? '' : 'mt-5'}`}>
              {wishButton}
              <ShareButton title={title} />
            </div>
          </section>
          <p className="mt-5 text-small leading-relaxed text-mute">
            {distanceKm !== null &&
              !mine &&
              `${text.far(placeLabel(place), formatDistance(distanceKm))} `}
            {text.placeNote}
          </p>
        </div>
        <div className="mt-10 grid gap-8 xl:grid-cols-[minmax(0,1fr)_300px] xl:gap-14">
          <section>
            <h2 className="text-lead font-semibold">{text.description}</h2>
            <p className="mt-3 max-w-[60ch] leading-relaxed break-words whitespace-pre-line text-ink2">
              {listing.description}
            </p>
          </section>
          <section>
            <h2 className="text-lead font-semibold">{text.details}</h2>
            <dl className="mt-2 divide-y divide-line text-ui">
              {[
                [text.category, category.at(-1)?.name],
                [text.condition, sr.condition[listing.condition]],
                [text.place, place.name],
                [text.published, formatDate(listing.publishedAt)],
              ].map(([label, value]) => (
                <div key={label} className="flex justify-between gap-4 py-3">
                  <dt className="text-mute">{label}</dt>
                  <dd className="text-right font-semibold">{value}</dd>
                </div>
              ))}
            </dl>
          </section>
        </div>
      </div>
      <div className="fixed inset-x-0 bottom-0 z-31 flex gap-2.5 border-t border-line bg-white px-5 pt-3 pb-[max(20px,env(safe-area-inset-bottom))] sm:px-8 lg:hidden">
        {wishButton}
        <ShareButton title={title} />
      </div>
      <WishDialog
        wanted={
          choosing ? { id, title, valueMinor: listing.valueMinor, photo: listing.photos[0] } : null
        }
        onClose={() => setParams({}, { replace: true, preventScrollReset: true })}
      />
    </>
  );
}

function Tag({ tone, children }: { tone?: 'mint'; children: React.ReactNode }) {
  return (
    <span
      className={`inline-flex h-7 items-center gap-1.5 rounded-sm px-2.5 text-small font-medium ${tone === 'mint' ? 'bg-mint-soft text-mint-dark' : 'bg-well text-ink2'}`}
    >
      {children}
    </span>
  );
}

function ShareButton({ title }: { title: string }) {
  async function share() {
    const url = window.location.origin + window.location.pathname;
    // Phones have their own way of sharing.
    if (navigator.share) await navigator.share({ title, url }).catch(() => undefined);
    else await navigator.clipboard.writeText(url).then(() => say(text.shared));
  }
  return (
    <IconButton
      icon={ShareNetworkIcon}
      variant="outline"
      size="lg"
      label={text.share}
      onClick={() => void share()}
    />
  );
}
