import { useEffect } from 'react';

/** In the browser tab and in the history. */
export function usePageTitle(title: string | undefined) {
  useEffect(() => {
    document.title = title ? `${title} · SWAPVERSE` : 'SWAPVERSE';
  }, [title]);
}
