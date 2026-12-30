import { ArrowClockwiseIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { Button } from './Button';

/** One part of the page could not be loaded. */
export function ErrorState({ onRetry }: { onRetry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-start rounded-3xl bg-ground p-6 lg:p-8">
      <p className="text-lead font-semibold">{sr.common.loadFailed}</p>
      <p className="mt-1 text-ui text-ink2">{sr.common.loadFailedHint}</p>
      <Button variant="outline" icon={ArrowClockwiseIcon} className="mt-5" onClick={onRetry}>
        {sr.common.tryAgain}
      </Button>
    </div>
  );
}
