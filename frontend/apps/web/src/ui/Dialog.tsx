import { Dialog as Base } from '@base-ui/react/dialog';
import { XIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import type { ReactNode } from 'react';
import { IconButton } from './IconButton';

type DialogProps = {
  open: boolean;
  onClose: () => void;
  title: string;
  /** Next to the title, e.g. a picture. */
  lead?: ReactNode;
  description?: ReactNode;
  children: ReactNode;
};

/** In the middle of the page; on a phone it slides in from the bottom. */
export function Dialog({ open, onClose, title, lead, description, children }: DialogProps) {
  return (
    <Base.Root open={open} onOpenChange={(next) => !next && onClose()}>
      <Base.Portal>
        <Base.Backdrop className="fixed inset-0 z-40 bg-scrim transition-opacity duration-180 data-ending-style:opacity-0 data-starting-style:opacity-0" />
        <Base.Viewport className="fixed inset-0 z-40 flex items-end justify-center sm:items-center sm:p-6">
          <Base.Popup className="flex max-h-[92dvh] w-full flex-col overflow-y-auto overscroll-contain rounded-t-[22px] bg-white p-5 pb-7 shadow-dialog transition duration-240 ease-[cubic-bezier(.2,.8,.2,1)] outline-none data-ending-style:translate-y-full data-starting-style:translate-y-full motion-reduce:transition-none sm:max-w-[560px] sm:rounded-3xl sm:p-8 sm:duration-180 sm:data-ending-style:translate-y-2 sm:data-ending-style:opacity-0 sm:data-starting-style:translate-y-2 sm:data-starting-style:opacity-0">
            <div className="flex items-start gap-4">
              {lead}
              <div className="min-w-0 flex-1 pt-1">
                <Base.Title className="t-24 break-words">{title}</Base.Title>
                {description && (
                  <Base.Description className="mt-1.5 text-ui leading-relaxed text-ink2">
                    {description}
                  </Base.Description>
                )}
              </div>
              <Base.Close
                render={<IconButton icon={XIcon} label={sr.common.close} className="-mt-1 -mr-2" />}
              />
            </div>
            {children}
          </Base.Popup>
        </Base.Viewport>
      </Base.Portal>
    </Base.Root>
  );
}
