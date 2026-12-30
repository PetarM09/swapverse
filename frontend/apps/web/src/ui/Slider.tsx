import { Slider as Base } from '@base-ui/react/slider';

type SliderProps = {
  label: string;
  value: number;
  min: number;
  max: number;
  /** How a value is read out, e.g. "do 4 km". */
  describe: (value: number) => string;
  onChange: (value: number) => void;
  /** When the person lets go, e.g. to start a search. */
  onCommit?: (value: number) => void;
  ends?: [string, string];
};

export function Slider({
  label,
  value,
  min,
  max,
  describe,
  onChange,
  onCommit,
  ends,
}: SliderProps) {
  return (
    <div>
      <Base.Root
        value={value}
        min={min}
        max={max}
        onValueChange={(next) => onChange(next)}
        onValueCommitted={(next) => onCommit?.(next)}
      >
        <Base.Control className="flex h-6 cursor-pointer touch-none items-center px-2.5">
          <Base.Track className="relative h-1 w-full rounded-full bg-track">
            <Base.Indicator className="rounded-full bg-ti" />
            <Base.Thumb
              getAriaLabel={() => label}
              getAriaValueText={(_, current) => describe(current)}
              className="size-5 rounded-full bg-white ring-[1.5px] ring-ti after:absolute after:-inset-3 has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-ti"
            />
          </Base.Track>
        </Base.Control>
      </Base.Root>
      {ends && (
        <div className="num mt-1 flex justify-between text-small text-mute" aria-hidden>
          <span>{ends[0]}</span>
          <span>{ends[1]}</span>
        </div>
      )}
    </div>
  );
}
