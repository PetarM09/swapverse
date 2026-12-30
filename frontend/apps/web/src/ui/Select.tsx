import { Select as Base } from '@base-ui/react/select';
import { CaretDownIcon, CheckIcon } from '@phosphor-icons/react';

type SelectProps<Value extends string> = {
  label: string;
  /** The label is only for screen readers, e.g. above a list. */
  hideLabel?: boolean;
  options: readonly { value: Value; label: string }[];
  value: Value;
  onChange: (value: Value) => void;
  className?: string;
};

export function Select<Value extends string>({
  label,
  hideLabel,
  options,
  value,
  onChange,
  className = '',
}: SelectProps<Value>) {
  return (
    <div className={className}>
      <Base.Root
        items={options}
        value={value}
        onValueChange={(next) => next !== null && onChange(next)}
      >
        <Base.Label className={hideLabel ? 'sr-only' : 'mb-1.5 block text-small font-medium'}>
          {label}
        </Base.Label>
        <Base.Trigger
          className={`flex w-full cursor-pointer items-center justify-between gap-2 rounded-lg bg-white px-3.5 text-ui whitespace-nowrap ring-1 ring-edge ring-inset hover:ring-ctl ${hideLabel ? 'h-11 font-medium' : 'h-12'}`}
        >
          <Base.Value />
          <Base.Icon>
            <CaretDownIcon size={15} className="text-mute" aria-hidden />
          </Base.Icon>
        </Base.Trigger>
        <Base.Portal>
          <Base.Positioner
            sideOffset={6}
            alignItemWithTrigger={false}
            className="z-50 outline-none"
          >
            <Base.Popup className="min-w-(--anchor-width) rounded-xl bg-white p-1.5 shadow-pop ring-1 ring-line outline-none">
              <Base.List>
                {options.map((option) => (
                  <Base.Item
                    key={option.value}
                    value={option.value}
                    className="flex h-11 cursor-pointer items-center justify-between gap-6 rounded-lg px-3 text-ui outline-none data-highlighted:bg-ground data-selected:font-semibold"
                  >
                    <Base.ItemText>{option.label}</Base.ItemText>
                    <Base.ItemIndicator>
                      <CheckIcon size={16} weight="bold" className="text-ti" aria-hidden />
                    </Base.ItemIndicator>
                  </Base.Item>
                ))}
              </Base.List>
            </Base.Popup>
          </Base.Positioner>
        </Base.Portal>
      </Base.Root>
    </div>
  );
}
