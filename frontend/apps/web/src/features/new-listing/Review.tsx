import { publishListingMutation, type MyListing } from '@swapverse/api';
import { formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { refresh } from '../../app/queryClient';
import { useAccount } from '../../app/useAccount';
import { Button, LinkButton } from '../../ui/Button';
import { Checkbox } from '../../ui/Checkbox';
import { Notice } from '../../ui/Notice';
import { useCategories, wantedRows } from '../categories/categories';
import { stepPath, type Step } from './steps';

const text = sr.wizard.review;

/** Screen 34, what is saved and not what is typed. */
export function Review({ draft }: { draft: MyListing }) {
  const { account } = useAccount();
  const navigate = useNavigate();
  const [mine, setMine] = useState(false);
  const { wants } = draft;
  const wanted = wantedRows(useCategories(), wants.categories);
  const publish = useMutation({
    ...publishListingMutation(),
    onSuccess: async () => {
      await navigate(`/my/listings/${draft.id}/published`, { replace: true });
      void refresh('getMyListing', 'myListings', 'findListings', 'listCategories', 'wishOptions');
    },
  });
  const receives =
    wants.maxReceiveMinor === null
      ? text.receivesAny
      : text.receives(formatMoney(wants.maxReceiveMinor));
  const rows: [step: Step, label: string, main: string, more: string][] = [
    [
      'item',
      text.item,
      draft.title,
      `${draft.category.at(-1)?.name ?? ''}, ${text.photos(draft.photos.length)}`,
    ],
    [
      'value',
      text.value,
      [
        draft.condition && sr.condition[draft.condition],
        draft.valueMinor !== null && sr.common.about(formatMoney(draft.valueMinor)),
      ]
        .filter(Boolean)
        .join(', '),
      '',
    ],
    [
      'wants',
      text.wants,
      wanted.map(({ name }) => name).join(` ${sr.common.or} `),
      [
        sr.listings.preferredCondition(sr.condition[wants.minCondition]),
        wants.acceptRelated && text.related,
      ]
        .filter(Boolean)
        .join('. '),
    ],
    [
      'terms',
      text.terms,
      `${text.pays(formatMoney(wants.maxPayMinor))}, ${receives}`,
      text.distance(wants.maxDistanceKm, draft.courier),
    ],
  ];
  return (
    <div className="pb-14">
      <h1 className="t-32 lg:t-40">{text.title}</h1>
      <dl className="mt-7 divide-y divide-line border-y border-line lg:mt-9">
        {rows.map(([step, label, main, more]) => (
          <div
            key={step}
            className="grid grid-cols-[minmax(0,1fr)_auto] gap-x-4 gap-y-1 py-5 sm:grid-cols-[150px_minmax(0,1fr)_auto]"
          >
            <dt className="col-start-1 text-small text-mute sm:text-ui">{label}</dt>
            <dd className="num col-start-1 min-w-0 leading-snug sm:col-start-2 sm:row-start-1">
              <span className="block font-semibold break-words">{main}</span>
              {more && <span className="mt-1 block text-ui text-ink2">{more}</span>}
            </dd>
            <dd className="col-start-2 row-start-1 sm:col-start-3">
              <Link
                to={stepPath(step, draft.id)}
                aria-label={`${text.edit}: ${label}`}
                className="rounded-xs text-ui font-medium text-ti hover:underline"
              >
                {text.edit}
              </Link>
            </dd>
          </div>
        ))}
      </dl>
      {account && !account.place && (
        <Notice tone="waiting" className="mt-6">
          {text.needsPlace}
        </Notice>
      )}
      {publish.error && (
        <Notice tone="error" className="mt-6">
          {publish.error.errors?.map(({ message }) => message).join('. ') || publish.error.title}
        </Notice>
      )}
      {account?.place ? (
        <>
          <div className="mt-6 text-ui leading-snug">
            <Checkbox
              label={text.mine}
              checked={mine}
              onChange={(event) => setMine(event.target.checked)}
            />
          </div>
          <Button
            size="xl"
            fullWidth
            className="mt-6"
            disabled={!mine}
            loading={publish.isPending}
            loadingText={text.publishing}
            onClick={() => publish.mutate({ path: { id: draft.id } })}
          >
            {text.publish}
          </Button>
        </>
      ) : (
        <LinkButton
          size="xl"
          fullWidth
          className="mt-6"
          to={`/welcome/location?${new URLSearchParams({ returnTo: stepPath('review', draft.id) })}`}
        >
          {text.choosePlace}
        </LinkButton>
      )}
    </div>
  );
}
