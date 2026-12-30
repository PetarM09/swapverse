import { CameraPlusIcon, CircleNotchIcon, StarIcon, XIcon } from '@phosphor-icons/react';
import { uploadPhoto, type Photo } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useId, useState } from 'react';
import { IconButton } from '../../ui/IconButton';
import { ItemImage } from '../../ui/ItemImage';
import { FieldError } from './FieldError';

const text = sr.wizard.item;
const MOST = 8;
const LARGEST = 10 * 1024 * 1024;

type PhotosFieldProps = {
  photos: Photo[];
  onChange: (update: (photos: Photo[]) => Photo[]) => void;
  /** A new listing gets its draft with the first photo. */
  listingId: () => Promise<number>;
  error?: string;
};

export function PhotosField({ photos, onChange, listingId, error }: PhotosFieldProps) {
  const id = useId();
  const [sending, setSending] = useState(0);
  const [failure, setFailure] = useState<string>();
  const room = MOST - photos.length - sending;

  async function send(files: File[]) {
    setFailure(undefined);
    const fine = files.filter((file) => {
      const reason = !['image/jpeg', 'image/png'].includes(file.type)
        ? text.photoType
        : file.size > LARGEST
          ? text.photoTooBig
          : undefined;
      if (reason) setFailure(reason);
      return !reason;
    });
    const chosen = fine.slice(0, room);
    setSending((count) => count + chosen.length);
    // One after another, so they stay in the order they were chosen.
    for (const photo of chosen) {
      try {
        const path = { id: await listingId() };
        const { data } = await uploadPhoto({ path, body: { photo }, throwOnError: true });
        onChange((current) => [...current, data]);
      } catch {
        setFailure(text.photoFailed);
      } finally {
        setSending((count) => count - 1);
      }
    }
  }

  return (
    <fieldset>
      <legend className="mb-1.5 text-small font-medium">{text.photos}</legend>
      <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
        {photos.map((photo, i) => (
          <ItemImage
            key={photo.id}
            photo={photo}
            alt=""
            className={`rounded-xl ${i === 0 ? 'col-span-2 row-span-2 aspect-[6/5]' : 'aspect-[6/5]'}`}
          >
            <span className="absolute top-2 right-2 flex gap-1.5">
              {i > 0 && (
                <IconButton
                  icon={StarIcon}
                  variant="white"
                  size="sm"
                  label={text.makeCover(i + 1)}
                  onClick={() =>
                    onChange((all) => [photo, ...all.filter((other) => other.id !== photo.id)])
                  }
                />
              )}
              <IconButton
                icon={XIcon}
                variant="white"
                size="sm"
                label={text.removePhoto(i + 1)}
                onClick={() => onChange((all) => all.filter((other) => other.id !== photo.id))}
              />
            </span>
            {i === 0 && (
              <span className="absolute bottom-3 left-3 rounded-sm bg-ink px-2.5 py-1 text-note font-medium text-white">
                {text.cover}
              </span>
            )}
          </ItemImage>
        ))}
        {Array.from({ length: sending }, (_, i) => (
          <span
            key={i}
            role="status"
            className="flex aspect-[6/5] items-center justify-center rounded-xl bg-well text-mute"
          >
            <CircleNotchIcon size={24} className="animate-spin" aria-hidden />
            <span className="sr-only">{text.uploading}</span>
          </span>
        ))}
        {room > 0 && (
          <label
            htmlFor={id}
            className={`flex cursor-pointer flex-col items-center justify-center gap-2 rounded-xl border border-dashed p-3 text-center text-small font-medium hover:bg-ground has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ti ${error ? 'border-tom' : 'border-ctl'} ${photos.length + sending === 0 ? 'col-span-full h-56' : 'aspect-[6/5]'}`}
          >
            <CameraPlusIcon size={24} className="text-ti" aria-hidden />
            {photos.length + sending === 0 ? text.addPhoto : text.addMore}
            <input
              id={id}
              type="file"
              accept="image/jpeg,image/png"
              multiple
              aria-invalid={error ? true : undefined}
              aria-describedby={error || failure ? `${id}-error` : undefined}
              onChange={(event) => {
                void send([...(event.target.files ?? [])]);
                event.target.value = '';
              }}
              className="sr-only"
            />
          </label>
        )}
      </div>
      <FieldError id={`${id}-error`}>{failure ?? error}</FieldError>
    </fieldset>
  );
}
