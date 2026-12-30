import { Toast } from '@base-ui/react/toast';
import { CheckCircleIcon, WarningCircleIcon, XIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import type { ReactNode } from 'react';
import { IconButton } from './IconButton';
import { toasts } from './toast';

function List() {
  const { toasts: shown } = Toast.useToastManager();
  return shown.map((toast) => (
    <Toast.Root
      key={toast.id}
      toast={toast}
      className="flex items-center gap-3 rounded-xl bg-ink py-2 pr-2 pl-4 text-ui text-white shadow-pop transition duration-180 data-ending-style:opacity-0 data-starting-style:translate-y-3 data-starting-style:opacity-0"
    >
      {toast.type === 'error' ? (
        <WarningCircleIcon
          size={20}
          weight="fill"
          className="shrink-0 text-tom-bright"
          aria-hidden
        />
      ) : (
        <CheckCircleIcon size={20} weight="fill" className="shrink-0 text-ti-bright" aria-hidden />
      )}
      <Toast.Title className="flex-1 leading-snug" />
      <Toast.Close
        render={
          <IconButton
            icon={XIcon}
            size="sm"
            label={sr.common.close}
            className="text-white hover:bg-white/10"
          />
        }
      />
    </Toast.Root>
  ));
}

export function Toasts({ children }: { children: ReactNode }) {
  return (
    <Toast.Provider toastManager={toasts}>
      {children}
      <Toast.Portal>
        <Toast.Viewport className="fixed right-5 bottom-24 left-5 z-50 flex flex-col gap-2 sm:right-auto sm:w-[380px] lg:bottom-6 lg:left-6">
          <List />
        </Toast.Viewport>
      </Toast.Portal>
    </Toast.Provider>
  );
}
