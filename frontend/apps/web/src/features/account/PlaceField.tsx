import { Combobox } from '@base-ui/react/combobox';
import { MapPinIcon, WarningCircleIcon, XIcon } from '@phosphor-icons/react';
import { findPlacesOptions, type Place } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useDeferredValue, useId, useState } from 'react';

const text = sr.place;

export const placeLabel = ({ name, city }: Place) => (name === city ? name : `${name}, ${city}`);

type PlaceFieldProps = {
  value: Place | null;
  onChange: (place: Place | null) => void;
  label?: string;
  help?: string;
  error?: string;
};

/** A part of town, never an address. The server searches, also without accents. */
export function PlaceField({ value, onChange, label = text.label, help, error }: PlaceFieldProps) {
  const id = useId();
  const [typed, setTyped] = useState(value ? placeLabel(value) : '');
  const q = useDeferredValue(typed.trim());
  const searching = q.length >= 2 && (!value || q !== placeLabel(value));
  const { data } = useQuery({
    ...findPlacesOptions({ query: { q, size: 8 } }),
    enabled: searching,
    staleTime: Infinity,
    placeholderData: keepPreviousData,
  });
  const places = searching ? (data?.items ?? []) : [];
  const border = error
    ? 'ring-2 ring-tom'
    : 'ring-1 ring-edge hover:ring-ctl focus-within:ring-2 focus-within:ring-ti';

  return (
    <Combobox.Root<Place>
      items={places}
      filter={null}
      value={value}
      inputValue={typed}
      onInputValueChange={setTyped}
      onValueChange={(place) => onChange(place)}
      itemToStringLabel={placeLabel}
      isItemEqualToValue={(a, b) => a.id === b.id}
    >
      <div>
        <label htmlFor={id} className="mb-1.5 block text-small font-medium">
          {label}
        </label>
        <Combobox.InputGroup
          className={`flex h-12 items-center gap-2.5 rounded-lg bg-white pl-3.5 text-ui ring-inset ${border}`}
        >
          <MapPinIcon size={19} className="shrink-0 text-mute" aria-hidden />
          <Combobox.Input
            id={id}
            placeholder={text.placeholder}
            aria-invalid={error ? true : undefined}
            className="h-full min-w-0 flex-1 bg-transparent outline-none placeholder:text-mute"
          />
          <Combobox.Clear
            aria-label={text.clear}
            className="flex size-11 shrink-0 items-center justify-center rounded-lg text-mute hover:text-ink"
          >
            <XIcon size={16} aria-hidden />
          </Combobox.Clear>
        </Combobox.InputGroup>
        {error ? (
          <p className="mt-2 flex items-center gap-1.5 text-small font-medium text-tom-dark">
            <WarningCircleIcon size={16} weight="fill" className="shrink-0" aria-hidden />
            {error}
          </p>
        ) : (
          help && <p className="mt-1.5 text-small text-mute">{help}</p>
        )}
      </div>
      <Combobox.Portal>
        <Combobox.Positioner sideOffset={6} className="z-50 outline-none">
          <Combobox.Popup className="max-h-80 w-(--anchor-width) overflow-y-auto rounded-xl bg-white p-1.5 shadow-pop ring-1 ring-line">
            <Combobox.Empty className="px-3 py-2.5 text-ui text-mute empty:hidden">
              {searching && data ? text.none : q.length < 2 ? text.typing : null}
            </Combobox.Empty>
            <Combobox.List>
              {(place: Place) => (
                <Combobox.Item
                  key={place.id}
                  value={place}
                  className="flex min-h-11 cursor-pointer items-center rounded-lg px-3 py-2 text-ui outline-none data-highlighted:bg-ground"
                >
                  {placeLabel(place)}
                </Combobox.Item>
              )}
            </Combobox.List>
          </Combobox.Popup>
        </Combobox.Positioner>
      </Combobox.Portal>
    </Combobox.Root>
  );
}
