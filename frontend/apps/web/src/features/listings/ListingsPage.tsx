import { MagnifyingGlassIcon, SlidersHorizontalIcon } from '@phosphor-icons/react';
import { findListingsOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { useAccount } from '../../app/useAccount';
import { usePageTitle } from '../../app/usePageTitle';
import nothing from '../../assets/objects/teleskop.webp';
import { Button } from '../../ui/Button';
import { Dialog } from '../../ui/Dialog';
import { EmptyState } from '../../ui/EmptyState';
import { ErrorState } from '../../ui/ErrorState';
import { Pagination } from '../../ui/Pagination';
import { Select } from '../../ui/Select';
import { ActiveFilters } from './ActiveFilters';
import { FilterFields } from './FilterFields';
import { PAGE_SIZE, readFilters, toQuery, writeFilters, type Filters } from './filters';
import { ListingGrid, ListingGridLoading } from './ListingGrid';

const text = sr.listings;

/** Screens 02, 04, 71, 92 and 93 */
export function ListingsPage() {
  usePageTitle(sr.navigation.listings);
  const { account, isPending: findingAccount } = useAccount();
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [filtersOpen, setFiltersOpen] = useState(false);
  const filters = readFilters(params);
  const measured = Boolean(filters.near ?? account?.place);
  const { data, isError, isPlaceholderData, refetch } = useQuery({
    ...findListingsOptions({
      query: toQuery(filters, { hasPlace: Boolean(account?.place), signedIn: Boolean(account) }),
    }),
    enabled: !findingAccount,
    placeholderData: keepPreviousData,
  });

  const show = (next: Partial<Filters>) =>
    void navigate(`/listings${writeFilters(next)}`, { preventScrollReset: true });
  const change = (patch: Partial<Filters>) => show({ ...filters, page: 0, ...patch });
  const clear = () =>
    show({ q: filters.q, sort: filters.sort === 'BEST' ? undefined : filters.sort });
  const total = data?.total ?? 0;
  const sorts = [
    ...(account && filters.offer ? [{ value: 'BEST' as const, label: sr.matches.sortBest }] : []),
    { value: 'NEWEST' as const, label: text.sortNewest },
    ...(measured ? [{ value: 'NEAREST' as const, label: text.sortNearest }] : []),
  ];

  return (
    <div className={`${content} pt-6 lg:pt-8`}>
      <SearchBar key={filters.q} q={filters.q ?? ''} onSearch={(q) => change({ q })} />
      <div className="mt-8 xl:grid xl:grid-cols-[268px_minmax(0,1fr)] xl:gap-12 lg:mt-10">
        <aside className="hidden xl:block" aria-label={text.filters}>
          <FilterFields filters={filters} onChange={change} />
        </aside>
        <section>
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="num t-28 mr-auto w-full sm:w-auto lg:t-32" aria-live="polite">
              {data ? text.count(total) : sr.navigation.listings}
            </h1>
            <Button
              variant="outline"
              icon={SlidersHorizontalIcon}
              className="flex-1 sm:flex-none xl:hidden"
              onClick={() => setFiltersOpen(true)}
            >
              {text.filters}
            </Button>
            {sorts.length > 1 && (
              <Select
                label={text.sort}
                hideLabel
                options={sorts}
                value={filters.sort ?? 'NEWEST'}
                onChange={(sort) => change({ sort: sort === 'NEWEST' ? undefined : sort })}
                className="flex-1 sm:w-52 sm:flex-none"
              />
            )}
          </div>
          <ActiveFilters filters={filters} onChange={change} onClear={clear} />
          <div className={`mt-7 transition-opacity ${isPlaceholderData ? 'opacity-60' : ''}`}>
            {isError ? (
              <ErrorState onRetry={() => void refetch()} />
            ) : !data ? (
              <ListingGridLoading width="narrow" />
            ) : data.items.length === 0 ? (
              <EmptyState title={text.noneTitle} text={text.noneText} image={nothing}>
                <Button size="lg" onClick={() => show({})}>
                  {text.clearFilters}
                </Button>
              </EmptyState>
            ) : (
              <ListingGrid listings={data.items} width="narrow" />
            )}
          </div>
          <Pagination
            page={filters.page}
            pages={Math.ceil(total / PAGE_SIZE)}
            linkTo={(page) => `/listings${writeFilters({ ...filters, page })}`}
          />
        </section>
      </div>
      <Dialog open={filtersOpen} onClose={() => setFiltersOpen(false)} title={text.filters}>
        <div className="mt-6">
          <FilterFields filters={filters} onChange={change} />
        </div>
        <Button
          size="lg"
          fullWidth
          className="sticky bottom-0 mt-2 shrink-0 shadow-[0_0_0_12px_#fff]"
          onClick={() => setFiltersOpen(false)}
        >
          {text.showResults(total)}
        </Button>
      </Dialog>
    </div>
  );
}

function SearchBar({ q, onSearch }: { q: string; onSearch: (q: string) => void }) {
  return (
    <form
      role="search"
      onSubmit={(event) => {
        event.preventDefault();
        onSearch(String(new FormData(event.currentTarget).get('q') ?? '').trim());
      }}
      className="flex h-[52px] items-center gap-3 rounded-2xl bg-white pr-1.5 pl-4 ring-1 ring-edge ring-inset focus-within:ring-2 focus-within:ring-ti hover:ring-ctl lg:h-[60px] lg:pr-2 lg:pl-5"
    >
      <MagnifyingGlassIcon size={21} className="shrink-0 text-mute" aria-hidden />
      <input
        name="q"
        type="search"
        defaultValue={q}
        maxLength={100}
        aria-label={text.searchLabel}
        placeholder={text.searchPlaceholder}
        className="h-full min-w-0 flex-1 bg-transparent text-body outline-none placeholder:text-mute"
      />
      <Button type="submit" className="h-10 lg:h-11">
        {text.search}
      </Button>
    </form>
  );
}
