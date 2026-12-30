import { Menu } from '@base-ui/react/menu';
import { DotsThreeIcon, PlusIcon } from '@phosphor-icons/react';
import { myListingsOptions, type ListingStatus, type MyListing } from '@swapverse/api';
import { formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link, useSearchParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { usePageTitle } from '../../app/usePageTitle';
import nothing from '../../assets/objects/bicikl.webp';
import { Button, LinkButton } from '../../ui/Button';
import { EmptyState } from '../../ui/EmptyState';
import { ErrorState } from '../../ui/ErrorState';
import { ItemImage } from '../../ui/ItemImage';
import { Pagination } from '../../ui/Pagination';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { StatusBadge } from '../../ui/StatusBadge';
import { useCategories, wantedRows } from '../categories/categories';
import { CategoryIcon } from '../categories/CategoryIcon';
import { continuePath } from '../new-listing/steps';
import { useListingActions } from './useListingActions';

const text = sr.myListings;
const SIZE = 20;
const tabs = Object.keys(text.tabs) as ListingStatus[];

/** Screens 28, 29 and 96 */
export function MyListingsPage() {
  usePageTitle(text.title);
  const [params] = useSearchParams();
  const status = tabs.find((tab) => tab === params.get('status'));
  const page = Math.max(0, Number(params.get('page')) || 0);
  const { data, isError, refetch } = useQuery({
    ...myListingsOptions({ query: { status: status && [status], page, size: SIZE } }),
    placeholderData: keepPreviousData,
  });
  const counts = data?.counts ?? {};
  const all = Object.values(counts).reduce((sum, count) => sum + count, 0);
  const link = (tab: ListingStatus | undefined, to = 0) =>
    `/my/listings?${new URLSearchParams({ ...(tab && { status: tab }), ...(to > 0 && { page: String(to) }) })}`;

  if (data && all === 0) {
    return (
      <div className={`${content} pt-8 lg:pt-12`}>
        <h1 className="t-32 mb-7 lg:t-48">{text.title}</h1>
        <EmptyState title={text.noneTitle} text={text.noneText} image={nothing}>
          <LinkButton to="/my/listings/new/item" size="xl">
            {text.publishFirst}
          </LinkButton>
        </EmptyState>
      </div>
    );
  }
  return (
    <div className={`${content} pt-8 lg:pt-12`}>
      <div className="flex items-center justify-between gap-4">
        <h1 className="t-32 lg:t-48">{text.title}</h1>
        <LinkButton to="/my/listings/new/item" icon={PlusIcon} className="max-sm:hidden">
          {sr.navigation.newListing}
        </LinkButton>
      </div>
      <nav
        aria-label={text.title}
        className="-mx-5 mt-5 flex gap-6 overflow-x-auto border-b border-line px-5 text-ui [scrollbar-width:none] sm:mx-0 sm:px-0 lg:mt-7"
      >
        {([undefined, ...tabs] as const)
          .filter((tab) => tab === undefined || tab === status || (counts[tab] ?? 0) > 0)
          .map((tab) => (
            <Link
              key={tab ?? 'all'}
              to={link(tab)}
              aria-current={tab === status ? 'page' : undefined}
              className="relative flex h-12 shrink-0 items-center gap-2 text-ink2 hover:text-ink aria-[current=page]:font-semibold aria-[current=page]:text-ink aria-[current=page]:after:absolute aria-[current=page]:after:inset-x-0 aria-[current=page]:after:bottom-0 aria-[current=page]:after:h-0.5 aria-[current=page]:after:bg-ti"
            >
              {tab ? text.tabs[tab] : text.all}
              <span className="num font-normal text-mute">{tab ? (counts[tab] ?? 0) : all}</span>
            </Link>
          ))}
      </nav>
      {isError ? (
        <div className="mt-8">
          <ErrorState onRetry={() => void refetch()} />
        </div>
      ) : !data ? (
        <Loading>
          {Array.from({ length: 4 }, (_, i) => (
            <Skeleton key={i} className="mt-5 h-28 rounded-2xl" />
          ))}
        </Loading>
      ) : data.items.length === 0 ? (
        <p className="py-16 text-center text-ink2">{text.noneInTab}</p>
      ) : (
        <ul className="divide-y divide-line">
          {data.items.map((listing) => (
            <Row key={listing.id} listing={listing} />
          ))}
        </ul>
      )}
      <Pagination
        page={page}
        pages={Math.ceil((data?.total ?? 0) / SIZE)}
        linkTo={(next) => link(status, next)}
      />
    </div>
  );
}

function Row({ listing }: { listing: MyListing }) {
  const { id, status, title, condition, valueMinor, photos } = listing;
  const { main, others, dialogs } = useListingActions(listing);
  const rows = wantedRows(useCategories(), listing.wants.categories);
  const [happening, detail] = text.hint[status];
  const name = title || text.untitled;
  const to = status === 'DRAFT' ? continuePath(listing) : `/my/listings/${id}`;
  const facts = [
    condition && sr.condition[condition],
    valueMinor !== null && sr.common.about(formatMoney(valueMinor)),
  ];
  return (
    <li className="grid grid-cols-[104px_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-4 py-5 lg:grid-cols-[140px_minmax(0,1.3fr)_minmax(0,1fr)_minmax(0,1fr)_auto] lg:gap-x-8">
      <ItemImage photo={photos[0]} alt="" className="aspect-[5/4] rounded-xl" />
      <div className="min-w-0">
        <StatusBadge status={status} />
        <p className="mt-2 truncate font-semibold lg:text-lead">
          <Link to={to} className="rounded-xs hover:underline">
            {name}
          </Link>
        </p>
        <p className="num mt-0.5 truncate text-small text-mute">
          {facts.filter(Boolean).join(', ')}
        </p>
      </div>
      <div className="col-span-2 hidden min-w-0 text-ui lg:col-span-1 lg:block">
        <p className="mb-1.5 text-small text-mute">{text.wants}</p>
        {rows.slice(0, 2).map((row) => (
          <p key={row.slug} className="flex items-center gap-2 leading-relaxed">
            <CategoryIcon slug={row.slug} size={18} />
            <span className="truncate">{row.name}</span>
          </p>
        ))}
        {rows.length > 2 && <p className="num text-small text-mute">+ {rows.length - 2}</p>}
        {rows.length === 0 && (
          <Link to={to} className="rounded-xs font-medium text-ti hover:underline">
            {text.addWants}
          </Link>
        )}
      </div>
      <div className="hidden leading-snug lg:block">
        <p className="text-ui font-semibold">{happening}</p>
        <p className="mt-1 text-small text-mute">{detail}</p>
      </div>
      <div className="flex items-center justify-end gap-1.5 max-sm:self-start sm:gap-2">
        {main ? (
          <Button
            variant={status === 'PAUSED' ? 'ink' : 'outline'}
            className="max-sm:hidden"
            onClick={main.run}
          >
            {main.label}
          </Button>
        ) : (
          <LinkButton to={to} variant="outline" className="max-sm:hidden">
            {text.open}
          </LinkButton>
        )}
        <Menu.Root>
          <Menu.Trigger
            aria-label={text.more(name)}
            className="flex size-11 cursor-pointer items-center justify-center rounded-lg hover:bg-ground"
          >
            <DotsThreeIcon size={24} weight="bold" aria-hidden />
          </Menu.Trigger>
          <Menu.Portal>
            <Menu.Positioner align="end" sideOffset={6} className="z-50 outline-none">
              <Menu.Popup className="w-64 rounded-2xl bg-white p-2 shadow-pop ring-1 ring-line outline-none">
                {[...(main ? [main] : []), ...others].map(
                  ({ label, icon: ActionIcon, danger, run }) => (
                    <Menu.Item
                      key={label}
                      onClick={run}
                      className={`flex h-11 cursor-pointer items-center gap-3 rounded-lg px-3 text-ui outline-none data-highlighted:bg-ground ${danger ? 'text-tom' : ''}`}
                    >
                      <ActionIcon size={19} aria-hidden />
                      {label}
                    </Menu.Item>
                  ),
                )}
              </Menu.Popup>
            </Menu.Positioner>
          </Menu.Portal>
        </Menu.Root>
      </div>
      {dialogs}
    </li>
  );
}
