import { sr } from '@swapverse/i18n';
import type { ReactNode } from 'react';

/** Shown only when loading takes longer than 300 ms, so that quick pages do not flicker. */
export function Loading({ children }: { children: ReactNode }) {
  return (
    <div role="status" className="animate-[appear_1ms_300ms_both]">
      <span className="sr-only">{sr.common.loading}</span>
      {children}
    </div>
  );
}

export function Skeleton({ className }: { className: string }) {
  return (
    <span
      className={`block animate-pulse rounded-md bg-well motion-reduce:animate-none ${className}`}
    />
  );
}
