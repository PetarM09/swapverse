import { ArrowRightIcon, InfoIcon } from '@phosphor-icons/react';
import {
  addVersionMutation,
  listVersionsOptions,
  type ListingVersion,
  type MyListing,
} from '@swapverse/api';
import { formatClock, formatDate } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation, useQuery } from '@tanstack/react-query';
import { content } from '../../app/layouts/content';
import { refresh } from '../../app/queryClient';
import { usePageTitle } from '../../app/usePageTitle';
import { Breadcrumbs } from '../../ui/Breadcrumbs';
import { Button } from '../../ui/Button';
import { ErrorState } from '../../ui/ErrorState';
import { ItemImage } from '../../ui/ItemImage';
import { say, sayError } from '../../ui/toast';
import { contentOf, toNewVersion } from '../listing-form/form';
import { OwnListing } from './OwnListing';
import { versionChanges } from './versionChanges';

const text = sr.myListings.versionsPage;

/** Screen 38 */
export function VersionsPage() {
  return <OwnListing>{(listing) => <Versions listing={listing} />}</OwnListing>;
}

function Versions({ listing }: { listing: MyListing }) {
  const { id, title, photos, status } = listing;
  usePageTitle(text.title);
  const { data, isError, refetch } = useQuery(listVersionsOptions({ path: { id } }));
  const restore = useMutation({
    ...addVersionMutation(),
    onSuccess: () => say(sr.myListings.saved),
    onError: (problem) =>
      sayError(problem.status === 409 ? sr.myListings.changed : sr.common.unexpectedError),
    onSettled: () =>
      refresh(
        'getMyListing',
        'myListings',
        'listVersions',
        'findListings',
        'getListing',
        'getMatches',
      ),
  });
  const current = listing.version ?? 1;
  const changeable = status === 'ACTIVE' || status === 'PAUSED';
  const putBack = (version: ListingVersion) =>
    restore.mutate({ path: { id }, body: toNewVersion(contentOf(version), current) });

  return (
    <div className={`${content} pt-5 lg:pt-8`}>
      <Breadcrumbs
        items={[
          { label: sr.myListings.title, to: '/my/listings' },
          { label: title, to: `/my/listings/${id}` },
          { label: text.crumb },
        ]}
      />
      <div className="mt-6 grid gap-10 lg:grid-cols-[320px_minmax(0,1fr)] lg:gap-14 xl:grid-cols-[400px_minmax(0,1fr)] xl:gap-20">
        <div>
          <h1 className="t-32 lg:t-40">{text.title}</h1>
          <p className="mt-3.5 text-ui leading-relaxed text-ink2">{text.text}</p>
          <ItemImage
            photo={photos[0]}
            alt={title}
            className="mt-7 hidden aspect-[5/4] rounded-3xl lg:block"
          />
        </div>
        <div>
          {isError && <ErrorState onRetry={() => void refetch()} />}
          <ol className="divide-y divide-line">
            {data?.map((version, i) => (
              <li key={version.version} className="py-6 first:pt-0">
                <div className="flex items-center gap-4">
                  <span
                    aria-hidden
                    className={`num flex size-10 shrink-0 items-center justify-center rounded-lg font-semibold ${version.version === current ? 'bg-ti text-white' : 'bg-well'}`}
                  >
                    {version.version}
                  </span>
                  <div className="min-w-0 flex-1 leading-snug">
                    <h2 className="font-semibold">{text.version(version.version)}</h2>
                    <p className="num mt-0.5 text-small text-mute">
                      {formatDate(version.createdAt)} u {formatClock(version.createdAt)}
                    </p>
                  </div>
                  {version.version === current ? (
                    <span className="rounded-sm bg-ti-soft px-2.5 py-1 text-small font-medium text-ti-dark">
                      {text.current}
                    </span>
                  ) : (
                    changeable && (
                      <Button
                        variant="outline"
                        size="sm"
                        disabled={restore.isPending}
                        onClick={() => putBack(version)}
                      >
                        {text.restore}
                      </Button>
                    )
                  )}
                </div>
                <dl className="mt-4 divide-y divide-line rounded-xl bg-ground px-4 sm:ml-14">
                  {versionChanges(version, data[i + 1]).map(({ label, before, after }) => (
                    <div
                      key={label}
                      className="flex flex-wrap gap-x-6 gap-y-1 py-3 text-ui sm:flex-nowrap"
                    >
                      <dt className="w-32 shrink-0 text-mute">{label}</dt>
                      <dd className="num flex min-w-0 flex-wrap items-center gap-x-2.5">
                        {before && (
                          <>
                            <s className="text-mute">{before}</s>
                            <ArrowRightIcon size={14} className="text-mute" aria-hidden />
                          </>
                        )}
                        <span className="min-w-0 font-semibold break-words">{after}</span>
                      </dd>
                    </div>
                  ))}
                </dl>
              </li>
            ))}
          </ol>
          {changeable && current > 1 && (
            <p className="flex items-center gap-2.5 border-t border-line pt-5 text-small text-ink2">
              <InfoIcon size={18} className="shrink-0" aria-hidden />
              {text.restoreNote(current + 1)}
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
