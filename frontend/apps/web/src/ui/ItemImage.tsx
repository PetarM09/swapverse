import { ImageIcon } from '@phosphor-icons/react';
import type { Photo } from '@swapverse/api';
import type { ReactNode } from 'react';

type ItemImageProps = {
  photo: Photo | undefined;
  alt: string;
  /** The larger file, for the listing itself. */
  large?: boolean;
  className?: string;
  children?: ReactNode;
};

/** A photo fills the frame. Without one there is only the ground, e.g. for a draft. */
export function ItemImage({ photo, alt, large = false, className = '', children }: ItemImageProps) {
  return (
    <span className={`relative block overflow-hidden bg-well ${className}`}>
      {photo ? (
        <img
          src={large ? photo.url : photo.smallUrl}
          alt={alt}
          loading={large ? 'eager' : 'lazy'}
          className="absolute inset-0 size-full object-cover"
        />
      ) : (
        <ImageIcon size={28} className="absolute inset-0 m-auto text-ctl" aria-hidden />
      )}
      <span className="pointer-events-none absolute inset-0 rounded-[inherit] ring-1 ring-black/6 ring-inset" />
      {children}
    </span>
  );
}
