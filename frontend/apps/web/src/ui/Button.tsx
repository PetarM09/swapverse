import { CircleNotchIcon, type Icon } from '@phosphor-icons/react';
import type { ComponentProps } from 'react';
import { Link, type LinkProps } from 'react-router';

const variants = {
  primary: 'bg-ti text-white hover:bg-ti-hover active:bg-ti-press',
  ink: 'bg-ink text-white hover:bg-ink-hover active:bg-ink-press',
  outline: 'bg-white text-ink ring-1 ring-edge ring-inset hover:bg-ground active:bg-well',
  soft: 'bg-ground text-ink hover:bg-well active:bg-line',
  ghost: 'text-ink hover:bg-ground active:bg-well',
  danger: 'bg-tom text-white hover:bg-tom-hover active:bg-tom-press',
  dangerOutline: 'bg-white text-tom ring-1 ring-tom-line ring-inset hover:bg-tom-soft',
  white: 'bg-white text-ink hover:bg-ground active:bg-well',
  glass: 'text-white ring-1 ring-white/35 ring-inset hover:bg-white/10 active:bg-white/15',
};

const sizes = {
  sm: { box: 'h-9 gap-1.5 rounded-md px-3.5 text-small', icon: 16 },
  md: { box: 'h-11 gap-2 rounded-lg px-[18px] text-ui', icon: 18 },
  lg: { box: 'h-[52px] gap-2 rounded-lg px-6 text-body', icon: 20 },
  xl: { box: 'h-14 gap-2.5 rounded-xl px-7 text-lead', icon: 21 },
};

type Look = {
  variant?: keyof typeof variants;
  size?: keyof typeof sizes;
  icon?: Icon;
  fullWidth?: boolean;
};

const shape =
  'inline-flex items-center justify-center font-semibold whitespace-nowrap transition-colors duration-120';

type ButtonProps = ComponentProps<'button'> &
  Look & {
    /** Shows a spinner and loadingText, and ignores clicks. The colour stays the same. */
    loading?: boolean;
    loadingText?: string;
  };

export function Button({
  variant = 'primary',
  size = 'md',
  icon: ButtonIcon,
  fullWidth,
  loading = false,
  loadingText,
  disabled,
  type = 'button',
  className = '',
  children,
  ...button
}: ButtonProps) {
  const { box, icon } = sizes[size];
  const look =
    disabled && !loading
      ? 'cursor-default bg-well text-off'
      : `${variants[variant]} cursor-pointer`;

  return (
    <button
      type={type}
      disabled={disabled || loading}
      aria-busy={loading}
      className={`${shape} ${box} ${look} ${fullWidth ? 'w-full' : ''} ${className}`}
      {...button}
    >
      {loading ? (
        <CircleNotchIcon size={icon} className="animate-spin" aria-hidden />
      ) : (
        ButtonIcon && <ButtonIcon size={icon} aria-hidden />
      )}
      {loading ? (loadingText ?? children) : children}
    </button>
  );
}

/** Looks like a button, but leads to another page. */
export function LinkButton({
  variant = 'primary',
  size = 'md',
  icon: ButtonIcon,
  fullWidth,
  className = '',
  children,
  ...link
}: LinkProps & Look & { className?: string }) {
  const { box, icon } = sizes[size];
  return (
    <Link
      className={`${shape} ${box} ${variants[variant]} ${fullWidth ? 'w-full' : ''} ${className}`}
      {...link}
    >
      {ButtonIcon && <ButtonIcon size={icon} aria-hidden />}
      {children}
    </Link>
  );
}
