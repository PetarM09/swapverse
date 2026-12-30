import { XIcon, type Icon } from '@phosphor-icons/react';
import type { ComponentProps } from 'react';
import { Link, type LinkProps } from 'react-router';

const shape =
  'inline-flex h-9 items-center gap-1.5 rounded-md px-3 text-small font-medium whitespace-nowrap ring-inset transition-colors duration-120';
const plain = 'bg-white text-ink ring-1 ring-edge hover:bg-ground';
const selectedLook = 'bg-ti-soft text-ti-dark ring-1 ring-ti';

type ChipProps = ComponentProps<'button'> & { selected?: boolean; icon?: Icon };

/** One of a few choices. */
export function Chip({ selected = false, icon: ChipIcon, children, ...button }: ChipProps) {
  return (
    <button
      type="button"
      aria-pressed={selected}
      className={`${shape} ${selected ? selectedLook : plain}`}
      {...button}
    >
      {ChipIcon && <ChipIcon size={17} aria-hidden />}
      {children}
    </button>
  );
}

/** A choice that leads to another page. */
export function LinkChip({
  selected = false,
  children,
  ...link
}: LinkProps & { selected?: boolean }) {
  return (
    <Link
      aria-current={selected ? 'true' : undefined}
      className={`${shape} ${selected ? selectedLook : plain}`}
      {...link}
    >
      {children}
    </Link>
  );
}

/** Something chosen earlier, removed with a click. */
export function RemovableChip({
  label,
  removeLabel,
  onRemove,
}: {
  label: string;
  removeLabel: string;
  onRemove: () => void;
}) {
  return (
    <button
      type="button"
      aria-label={removeLabel}
      onClick={onRemove}
      className={`${shape} ${plain}`}
    >
      {label}
      <XIcon size={13} className="opacity-70" aria-hidden />
    </button>
  );
}
