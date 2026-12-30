import type { ListingStatus } from '@swapverse/api';
import { sr } from '@swapverse/i18n';

const looks: Record<ListingStatus, [box: string, dot: string]> = {
  DRAFT: ['bg-white text-ink2 ring-1 ring-edge ring-inset', 'bg-ctl'],
  ACTIVE: ['bg-mint-soft text-mint-dark', 'bg-mint'],
  RESERVED: ['bg-ti-soft text-ti-dark', 'bg-ti'],
  PAUSED: ['bg-well text-ink2', 'bg-off'],
  TRADED: ['bg-ink text-white', 'bg-white'],
  WITHDRAWN: ['bg-white text-mute ring-1 ring-line ring-inset', 'bg-ctl'],
};

export function StatusBadge({ status }: { status: ListingStatus }) {
  const [box, dot] = looks[status];
  return (
    <span
      className={`inline-flex h-[26px] items-center gap-[7px] rounded-sm px-2.5 text-note font-medium whitespace-nowrap ${box}`}
    >
      <span className={`size-[7px] rounded-full ${dot}`} />
      {sr.listingStatus[status]}
    </span>
  );
}
