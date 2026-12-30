import { CheckIcon, PlusIcon, WarningCircleIcon } from '@phosphor-icons/react';
import { addWishMutation, wishOptionsOptions, type Photo, type WishOption } from '@swapverse/api';
import { formatDistance, formatMoney } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { useMutation, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { refresh } from '../../app/queryClient';
import { Button } from '../../ui/Button';
import { Dialog } from '../../ui/Dialog';
import { ErrorState } from '../../ui/ErrorState';
import { ItemImage } from '../../ui/ItemImage';
import { Notice } from '../../ui/Notice';
import { Loading, Skeleton } from '../../ui/Skeleton';
import { say } from '../../ui/toast';

const text = sr.wishes.dialog;

type Wanted = { id: number; title: string; valueMinor: number; photo: Photo | undefined };

/** Screen 08: for which of my items is this wanted. */
export function WishDialog({ wanted, onClose }: { wanted: Wanted | null; onClose: () => void }) {
  // Stays on the page while the dialog is closing.
  const [last, setLast] = useState(wanted);
  if (wanted && wanted !== last) setLast(wanted);
  const shown = wanted ?? last;
  if (!shown) return null;
  return (
    <Dialog
      open={wanted !== null}
      onClose={onClose}
      title={text.title(shown.title)}
      description={text.text(formatMoney(shown.valueMinor))}
      lead={<ItemImage photo={shown.photo} alt="" className="size-16 shrink-0 rounded-xl" />}
    >
      <Options key={shown.id} wantedId={shown.id} onDone={onClose} />
    </Dialog>
  );
}

/** Why it cannot be given, or how much cash goes with it. */
function describe({ blocked, netCashMinor, distanceKm, limit }: WishOption): string {
  const cash = formatMoney(netCashMinor);
  switch (blocked) {
    case 'PAY_LIMIT':
      return text.payLimit(cash, formatMoney(limit ?? 0));
    case 'RECEIVE_LIMIT':
      return text.receiveLimit(cash, formatMoney(limit ?? 0));
    case 'DISTANCE':
      return text.distance(formatDistance(distanceKm), limit ?? 0);
    case 'PAUSED':
      return text.paused;
    case 'IN_PROPOSAL':
      return text.inProposal;
    case null:
      if (netCashMinor === 0) return text.even;
      return netCashMinor > 0 ? text.pays(cash) : text.receives(cash);
  }
}

function Options({ wantedId, onDone }: { wantedId: number; onDone: () => void }) {
  const [chosen, setChosen] = useState<number[]>([]);
  const { data, isError, refetch } = useQuery(wishOptionsOptions({ query: { listing: wantedId } }));
  const add = useMutation({
    ...addWishMutation(),
    onSuccess: () => {
      say(text.saved(chosen.length));
      void refresh('myWishes', 'wishOptions', 'getMyListing', 'getMatches');
      onDone();
    },
    onError: () => void refresh('wishOptions'),
  });
  const toggle = (id: number) =>
    setChosen(chosen.includes(id) ? chosen.filter((other) => other !== id) : [...chosen, id]);

  if (isError) {
    return (
      <div className="mt-6">
        <ErrorState onRetry={() => void refetch()} />
      </div>
    );
  }
  if (!data) {
    return (
      <Loading>
        <Skeleton className="mt-6 h-20 rounded-2xl" />
        <Skeleton className="mt-2.5 h-20 rounded-2xl" />
      </Loading>
    );
  }
  return (
    <>
      {add.error && (
        <Notice tone="error" className="mt-6">
          {add.error.title || sr.common.unexpectedError}
        </Notice>
      )}
      <ul className="mt-6 flex flex-col gap-2.5">
        {data.map((option) => (
          <li key={option.listingId}>
            <OptionRow
              option={option}
              checked={option.wished || chosen.includes(option.listingId)}
              onToggle={() => toggle(option.listingId)}
            />
          </li>
        ))}
        <li>
          <Link
            to={`/my/listings/new/item?wish=${wantedId}`}
            className="flex items-center gap-4 rounded-2xl border border-dashed border-ctl p-3 hover:bg-ground"
          >
            <span className="flex size-14 shrink-0 items-center justify-center rounded-lg bg-ti-soft text-ti">
              <PlusIcon size={22} aria-hidden />
            </span>
            <span className="leading-snug">
              <span className="block font-semibold">{text.new}</span>
              <span className="mt-0.5 block text-small text-ink2">{text.newHint}</span>
            </span>
          </Link>
        </li>
      </ul>
      <p className="mt-5 text-small leading-relaxed text-mute">{text.note}</p>
      <Button
        size="lg"
        fullWidth
        className="mt-5 shrink-0"
        disabled={chosen.length === 0}
        loading={add.isPending}
        loadingText={sr.common.saving}
        onClick={() => add.mutate({ body: { wantedId, listingIds: chosen } })}
      >
        {text.submit}
      </Button>
    </>
  );
}

const fixes: Partial<Record<NonNullable<WishOption['blocked']>, [label: string, page: string]>> = {
  PAY_LIMIT: [text.changeLimit, '/wants'],
  RECEIVE_LIMIT: [text.changeLimit, '/wants'],
  DISTANCE: [text.changeLimit, '/wants'],
  PAUSED: [text.resume, ''],
};

type OptionRowProps = { option: WishOption; checked: boolean; onToggle: () => void };

function OptionRow({ option, checked, onToggle }: OptionRowProps) {
  const { listingId, title, photo, blocked, wished } = option;
  const disabled = wished || blocked !== null;
  const fix = blocked && fixes[blocked];
  return (
    <div
      className={`relative flex items-center gap-4 rounded-2xl p-3 ring-inset ${checked ? 'bg-ti-soft/50 ring-2 ring-ti' : 'ring-1 ring-line'} ${disabled ? '' : 'hover:bg-ground'}`}
    >
      <ItemImage photo={photo} alt="" className="size-14 shrink-0 rounded-lg" />
      <div className="min-w-0 flex-1 leading-snug">
        <label htmlFor={`wish-${listingId}`} className="block truncate font-semibold">
          {title}
          {!disabled && <span className="absolute inset-0 cursor-pointer rounded-2xl" />}
        </label>
        <p
          className={`num mt-0.5 flex items-start gap-1.5 text-small ${blocked ? 'text-tom-dark' : 'text-ink2'}`}
        >
          {blocked && (
            <WarningCircleIcon size={16} weight="fill" className="mt-0.5 shrink-0" aria-hidden />
          )}
          {wished ? text.wished : describe(option)}
        </p>
        {fix && !wished && (
          <Link
            to={`/my/listings/${listingId}${fix[1]}`}
            className="mt-1 inline-block rounded-xs text-small font-medium text-ti hover:underline"
          >
            {fix[0]}
          </Link>
        )}
      </div>
      {(!blocked || wished) && (
        <span className="relative flex size-6 shrink-0">
          <input
            id={`wish-${listingId}`}
            type="checkbox"
            checked={checked}
            disabled={disabled}
            onChange={onToggle}
            className="size-6 appearance-none rounded-sm bg-white ring-[1.5px] ring-ctl ring-inset checked:bg-ti checked:ring-0 disabled:opacity-60"
          />
          {checked && (
            <CheckIcon
              size={15}
              weight="bold"
              className="pointer-events-none absolute inset-0 m-auto text-white"
              aria-hidden
            />
          )}
        </span>
      )}
    </div>
  );
}
