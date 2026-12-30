import { CaretRightIcon } from '@phosphor-icons/react';
import { listVersionsOptions, myWishesOptions, type MyListing } from '@swapverse/api';
import { formatDate, formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { Link, Navigate } from 'react-router';
import { content } from '../../app/layouts/content';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import { Breadcrumbs } from '../../ui/Breadcrumbs';
import { Button } from '../../ui/Button';
import { Card } from '../../ui/Card';
import { ItemImage } from '../../ui/ItemImage';
import { Notice } from '../../ui/Notice';
import { StatusBadge } from '../../ui/StatusBadge';
import { useCategories, wantedRows } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';
import { Gallery } from '../listings/Gallery';
import { ListingMatches } from '../matches/ListingMatches';
import { continuePath } from '../new-listing/steps';
import { OwnListing } from './OwnListing';
import { useListingActions } from './useListingActions';

const text = sr.myListings;

/** Screen 36 */
export function MyListingPage() {
  return (
    <OwnListing>
      {(listing) =>
        listing.status === 'DRAFT' ? (
          <Navigate to={continuePath(listing)} replace />
        ) : (
          <Details listing={listing} />
        )
      }
    </OwnListing>
  );
}

function Details({ listing }: { listing: MyListing }) {
  const { status, title, condition, valueMinor, version } = listing;
  usePageTitle(title);
  const { account } = useAccount();
  const { main, others, dialogs } = useListingActions(listing);
  const facts = [
    condition && sr.condition[condition],
    valueMinor !== null && sr.common.about(formatMoney(valueMinor)),
    account?.place?.name,
    version !== null && text.version(version),
  ];
  const changeable = status === 'ACTIVE' || status === 'PAUSED';
  return (
    <div className={`${content} pt-5 lg:pt-8`}>
      <Breadcrumbs items={[{ label: text.title, to: '/my/listings' }, { label: title }]} />
      <div className="mt-5 grid gap-10 lg:grid-cols-[minmax(0,1fr)_320px] xl:grid-cols-[minmax(0,1fr)_400px] xl:gap-14">
        <div className="min-w-0">
          <Gallery photos={listing.photos} title={title} />
          <div className="mt-7 flex flex-wrap items-center justify-between gap-x-4 gap-y-2.5">
            <h1 className="t-28 min-w-0 break-words lg:t-40">{title}</h1>
            <StatusBadge status={status} />
          </div>
          <p className="num mt-2 text-ui text-ink2">{facts.filter(Boolean).join(', ')}</p>
          {status !== 'ACTIVE' && (
            <Notice tone="info" className="mt-6">
              {text.hint[status].join('. ')}.
            </Notice>
          )}
          <div className="mt-8 grid items-start gap-5 xl:grid-cols-2">
            {(changeable || status === 'RESERVED') && <ListingMatches listingId={listing.id} />}
            <Wants listing={listing} changeable={changeable} />
            <Wishes listingId={listing.id} />
          </div>
        </div>
        <aside>
          <div className="flex flex-col gap-2.5">
            {main && (
              <Button size="lg" icon={main.icon} fullWidth onClick={main.run}>
                {main.label}
              </Button>
            )}
            {others.map(({ label, icon: ActionIcon, danger, run }) => (
              <button
                key={label}
                type="button"
                onClick={run}
                className={`flex h-13 items-center gap-3.5 rounded-xl px-4 text-ui font-semibold ring-1 ring-inset ${danger ? 'text-tom ring-tom-line hover:bg-tom-soft' : 'ring-line hover:bg-ground'}`}
              >
                <ActionIcon size={20} aria-hidden />
                {label}
                <CaretRightIcon size={16} className="ml-auto opacity-60" aria-hidden />
              </button>
            ))}
          </div>
          <History listing={listing} />
        </aside>
      </div>
      {dialogs}
    </div>
  );
}

function Wants({ listing, changeable }: { listing: MyListing; changeable: boolean }) {
  const { wants, courier } = listing;
  const rows = wantedRows(useCategories(), wants.categories);
  const conditions = [
    [text.conditionLabel, sr.condition[wants.minCondition]],
    [text.relatedLabel, wants.acceptRelated ? text.yes : text.no],
    [text.payLabel, text.upTo(formatMoney(wants.maxPayMinor))],
    [
      text.receiveLabel,
      wants.maxReceiveMinor === null ? text.noLimit : text.upTo(formatMoney(wants.maxReceiveMinor)),
    ],
    [
      text.distanceLabel,
      `${text.upTo(`${wants.maxDistanceKm} ${sr.common.km}`)}${courier ? text.orCourier : ''}`,
    ],
  ];
  return (
    <Card className="p-5 lg:p-6">
      <div className="flex items-center justify-between gap-4">
        <h2 className="text-lead font-semibold">{text.wants}</h2>
        {changeable && (
          <Link
            to={`/my/listings/${listing.id}/wants`}
            aria-label={text.editWants}
            className="rounded-xs text-ui font-medium text-ti hover:underline"
          >
            {text.change}
          </Link>
        )}
      </div>
      <ul className="mt-3">
        {rows.map((row) => (
          <li key={row.slug} className="flex min-h-10 items-center gap-3">
            <CategoryIcon slug={row.slug} />
            {row.whole ? sr.wizard.wants.everyKind(row.name) : row.name}
          </li>
        ))}
      </ul>
      <dl className="num mt-3 divide-y divide-line border-t border-line text-ui">
        {conditions.map(([label, value]) => (
          <div key={label} className="flex justify-between gap-4 py-3">
            <dt className="text-mute">{label}</dt>
            <dd className="text-right font-semibold">{value}</dd>
          </div>
        ))}
      </dl>
    </Card>
  );
}

function Wishes({ listingId }: { listingId: number }) {
  const { data } = useQuery(myWishesOptions());
  const wishes = data?.filter((wish) => wish.listingId === listingId) ?? [];
  return (
    <Card className="p-5 lg:p-6">
      <h2 className="text-lead font-semibold">{text.wishes}</h2>
      <p className="mt-1 text-small leading-relaxed text-mute">{text.wishesHint}</p>
      <ul className="mt-3 divide-y divide-line">
        {wishes.map(({ wanted, state }) => (
          <li key={wanted.id} className="flex items-center gap-3.5 py-3">
            <ItemImage photo={wanted.photo} alt="" className="size-14 shrink-0 rounded-lg" />
            <div className="min-w-0 leading-snug">
              {state === 'GONE' ? (
                <span className="block truncate font-semibold text-mute">{wanted.title}</span>
              ) : (
                <Link
                  to={`/listings/${wanted.id}`}
                  className="block truncate rounded-xs font-semibold hover:underline"
                >
                  {wanted.title}
                </Link>
              )}
              <span className="num mt-0.5 block text-small text-mute">
                {state === 'GONE'
                  ? sr.wishes.state.GONE
                  : sr.common.about(formatMoney(wanted.valueMinor))}
              </span>
            </div>
          </li>
        ))}
      </ul>
      {data && (
        <Link
          to={wishes.length > 0 ? '/my/wishes' : '/listings'}
          className="mt-3 inline-block rounded-xs text-ui font-medium text-ti hover:underline"
        >
          {wishes.length > 0 ? sr.wishes.title : sr.wishes.browse}
        </Link>
      )}
    </Card>
  );
}

function History({ listing }: { listing: MyListing }) {
  const { data } = useQuery(listVersionsOptions({ path: { id: listing.id } }));
  if (!data) return null;
  return (
    <section className="mt-9">
      <h2 className="text-lead font-semibold">{text.happened}</h2>
      <ol className="mt-4">
        {data.map(({ version, createdAt }, i) => (
          <li key={version} className="relative pb-6 pl-6 last:pb-0">
            <span
              className={`absolute top-2 left-0 size-2.5 rounded-full ${i === 0 ? 'bg-ti' : 'bg-ctl'}`}
            />
            {i < data.length - 1 && (
              <span className="absolute top-6 bottom-0 left-[4.5px] w-px bg-line" />
            )}
            <p className="text-ui font-semibold">
              {version === 1 ? text.publishedEvent : text.changedEvent(version)}
            </p>
            <p className="num text-small text-mute">{formatDate(createdAt)}</p>
          </li>
        ))}
      </ol>
    </section>
  );
}
