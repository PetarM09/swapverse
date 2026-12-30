import { listCategoriesOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { content } from '../../app/layouts/content';
import { usePageTitle } from '../../app/usePageTitle';
import { ErrorState } from '../../ui/ErrorState';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { CategoryIcon } from '../categories/CategoryIcon';

const text = sr.listings;

/** Screen 05 */
export function CategoriesPage() {
  usePageTitle(text.categoriesTitle);
  const { data, isError, refetch } = useQuery(listCategoriesOptions());
  return (
    <div className={`${content} pt-8 lg:pt-14`}>
      <h1 className="t-32 lg:t-48">{text.categoriesTitle}</h1>
      <p className="mt-3 max-w-[560px] text-body text-ink2 lg:text-lead">{text.categoriesText}</p>
      <div className="mt-8 lg:mt-12">
        {isError ? (
          <ErrorState onRetry={() => void refetch()} />
        ) : !data ? (
          <Loading>
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
              {Array.from({ length: 8 }, (_, i) => (
                <Skeleton key={i} className="h-72 rounded-3xl" />
              ))}
            </div>
          </Loading>
        ) : (
          <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
            {data.map((group) => (
              <section
                key={group.slug}
                className="rounded-3xl p-5 ring-1 ring-line ring-inset lg:p-6"
              >
                <CategoryIcon slug={group.slug} size={28} />
                <h2 className="mt-4 flex items-baseline justify-between gap-3 text-lead font-semibold">
                  <Link to={`/categories/${group.slug}`} className="rounded-xs hover:underline">
                    {group.name}
                  </Link>
                  <span className="num text-small font-normal text-mute">{group.listings}</span>
                </h2>
                <ul className="mt-3 border-t border-line pt-2">
                  {group.children.map((kind) => (
                    <li key={kind.slug}>
                      <Link
                        to={`/categories/${kind.slug}`}
                        className="flex min-h-9 items-center justify-between gap-3 rounded-xs text-ui text-ink2 hover:text-ink hover:underline"
                      >
                        {kind.name}
                        <span className="num text-small text-mute">{kind.listings}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </section>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
