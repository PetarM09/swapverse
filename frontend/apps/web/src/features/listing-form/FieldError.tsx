import { WarningCircleIcon } from '@phosphor-icons/react';

export function FieldError({ id, children }: { id?: string; children: string | undefined }) {
  if (!children) return null;
  return (
    <p id={id} className="mt-2 flex items-center gap-1.5 text-small font-medium text-tom-dark">
      <WarningCircleIcon size={16} weight="fill" className="shrink-0" aria-hidden />
      {children}
    </p>
  );
}
