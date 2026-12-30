import { CaretLeftIcon, CaretRightIcon } from '@phosphor-icons/react';
import type { Photo } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useRef, useState } from 'react';
import { IconButton } from '../../ui/IconButton';
import { ItemImage } from '../../ui/ItemImage';

const text = sr.listings;

/** Swiped on a phone, with arrows and small pictures on a computer. */
export function Gallery({ photos, title }: { photos: Photo[]; title: string }) {
  const strip = useRef<HTMLDivElement>(null);
  const [index, setIndex] = useState(0);
  const show = (next: number) =>
    strip.current?.scrollTo({ left: next * strip.current.clientWidth, behavior: 'smooth' });
  const many = photos.length > 1;
  return (
    <div>
      <div className="relative -mx-5 sm:mx-0">
        <div
          ref={strip}
          onScroll={({ currentTarget: { scrollLeft, clientWidth } }) =>
            setIndex(Math.round(scrollLeft / clientWidth))
          }
          className="flex snap-x snap-mandatory overflow-x-auto overscroll-x-contain [scrollbar-width:none] sm:rounded-3xl"
        >
          {photos.map((photo, i) => (
            <ItemImage
              key={photo.id}
              photo={photo}
              large
              alt={sr.common.photo(title, i + 1, photos.length)}
              className="aspect-[4/3] w-full shrink-0 snap-center"
            />
          ))}
        </div>
        {many && (
          <>
            <span className="num absolute right-4 bottom-4 rounded-md bg-ink/85 px-3 py-1.5 text-small font-medium text-white">
              {text.photoOf(index + 1, photos.length)}
            </span>
            <IconButton
              icon={CaretLeftIcon}
              variant="white"
              label={text.previousPhoto}
              disabled={index === 0}
              onClick={() => show(index - 1)}
              className="absolute! top-1/2 left-4 max-sm:hidden -translate-y-1/2 disabled:invisible"
            />
            <IconButton
              icon={CaretRightIcon}
              variant="white"
              label={text.nextPhoto}
              disabled={index === photos.length - 1}
              onClick={() => show(index + 1)}
              className="absolute! top-1/2 right-4 max-sm:hidden -translate-y-1/2 disabled:invisible"
            />
          </>
        )}
      </div>
      {many && (
        <div className="mt-3 hidden grid-cols-6 gap-3 sm:grid">
          {photos.map((photo, i) => (
            <button
              key={photo.id}
              type="button"
              aria-label={sr.common.photo(title, i + 1, photos.length)}
              aria-current={i === index}
              onClick={() => show(i)}
              className="rounded-xl aria-[current=true]:outline-2 aria-[current=true]:outline-offset-2 aria-[current=true]:outline-ti"
            >
              <ItemImage photo={photo} alt="" className="aspect-[4/3] rounded-xl" />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
