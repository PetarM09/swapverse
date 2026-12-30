import { Toast } from '@base-ui/react/toast';

export const toasts = Toast.createToastManager();

/** A short confirmation, gone after five seconds. */
export const say = (title: string) => toasts.add({ title, timeout: 5000 });

/** Stays until the person closes it. */
export const sayError = (title: string) =>
  toasts.add({ title, type: 'error', timeout: 0, priority: 'high' });
