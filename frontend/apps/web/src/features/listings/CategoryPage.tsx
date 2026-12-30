import { findListingsOptions, getCategoryOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useParams, useSearchParams } from 'react-router';
import { content } from '../../app/layouts/content';
import { NotFoundPage } from '../../app/NotFoundPage';
import { statusOf } from '../../app/queryClient';
import { usePageTitle } from '../../app/usePageTitle';
import nothing from '../../assets/objects/kofer.webp';
import { Breadcrumbs } from '../../ui/Breadcrumbs';
import { LinkButton } from '../../ui/Button';
import { LinkChip } from '../../ui/Chip';
import { EmptyState } from '../../ui/EmptyState';
import { ErrorState } from '../../ui/ErrorState';
import { Pagination } from '../../ui/Pagination';
import { PAGE_SIZE, readFilters } from './filters';
import { ListingGrid, ListingGridLoading } from './ListingGrid';

const text = sr.listings;

/** Screen 06 */
export function CategoryPage() {
  const { slug = '' } = useParams();
  const [params] = useSearchParams();
  const { page } = readFilters(params);
  const category = useQuery(getCategoryOptions({ path: { slug } }));
  const listings = useQuery({
    ...findListingsOptions({ query: { category: slug, page, size: PAGE_SIZE } }),
    enabled: category.isSuccess,
    placeholderData: keepPreviousData,
  });
  usePageTitle(category.data?.name);

  if (statusOf(category.error) === 404) return <NotFoundPage />;
  if (category.isError || listings.isError) {
    return (
      <div className={`${content} pt-8 lg:pt-14`}>
        <ErrorState onRetry={() => void category.refetch().then(() => listings.refetch())} />
      </div>
    );
  }
  const { path = [], children = [], name = '' } = category.data ?? {};
  return (
    <div className={`${content} pt-6 lg:pt-8`}>
      <Breadcrumbs
        items={[
          { label: text.categoriesTitle, to: '/categories' },
          ...path.map((above, i) => ({
            label: above.name,
            to: i < path.length - 1 ? `/categories/${above.slug}` : undefined,
          })),
        ]}
      />
      <div className="mt-6 flex flex-wrap items-end justify-between gap-4">
        <h1 className="t-32 lg:t-48">{name}</h1>
        <LinkButton to={`/listings?category=${slug}`} variant="outline">
          {text.filters}
        </LinkButton>
      </div>
      {children.length > 0 && (
        <div className="mt-5 flex flex-wrap gap-2">
          {children.map((child) => (
            <LinkChip key={child.slug} to={`/categories/${child.slug}`}>
              {child.name}
              <span className="num font-normal text-mute">{child.listings}</span>
            </LinkChip>
          ))}
        </div>
      )}
      <div className="mt-8 lg:mt-10">
        {!listings.data ? (
          <ListingGridLoading />
        ) : listings.data.items.length === 0 ? (
          <EmptyState title={text.noneInCategory} text={text.noneText} image={nothing}>
            <LinkButton to="/listings" size="lg">
              {sr.home.allListings}
            </LinkButton>
          </EmptyState>
        ) : (
          <ListingGrid listings={listings.data.items} />
        )}
      </div>
      <Pagination
        page={page}
        pages={Math.ceil((listings.data?.total ?? 0) / PAGE_SIZE)}
        linkTo={(next) => `/categories/${slug}${next > 0 ? `?page=${next}` : ''}`}
      />
    </div>
  );
}
