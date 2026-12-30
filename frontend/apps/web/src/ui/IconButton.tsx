import type { Icon, IconWeight } from '@phosphor-icons/react';
import type { ComponentProps } from 'react';

const variants = {
  ghost: 'text-ink hover:bg-ground active:bg-well',
  outline: 'bg-white text-ink ring-1 ring-edge ring-inset hover:bg-ground active:bg-well',
  white: 'bg-white/90 text-ink hover:bg-white',
  selected: 'bg-ti text-white hover:bg-ti-hover',
};

type IconButtonProps = Omit<ComponentProps<'button'>, 'children'> & {
  icon: Icon;
  /** Read by screen readers and shown as a hint. */
  label: string;
  variant?: keyof typeof variants;
  weight?: IconWeight;
  size?: 'sm' | 'md' | 'lg';
};

const sizes = { sm: ['size-9', 18], md: ['size-11', 21], lg: ['size-[52px]', 22] } as const;

/** The reachable area is at least 44 px, also when the button looks smaller. */
export function IconButton({
  icon: ButtonIcon,
  label,
  variant = 'ghost',
  weight = 'regular',
  size = 'md',
  className = '',
  ...button
}: IconButtonProps) {
  const [box, icon] = sizes[size];
  return (
    <button
      type="button"
      aria-label={label}
      title={label}
      className={`relative inline-flex shrink-0 items-center justify-center rounded-lg transition-colors duration-120 after:absolute after:-inset-1 disabled:text-off ${box} ${variants[variant]} ${className}`}
      {...button}
    >
      <ButtonIcon size={icon} weight={weight} aria-hidden />
    </button>
  );
}
