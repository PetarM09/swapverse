import { sr } from '@swapverse/i18n';
import { Slider } from '../../ui/Slider';

type DistanceFieldProps = { label: string; value: number; onChange: (km: number) => void };

/** The farthest a person goes to hand an item over, 1 to 20 km. */
export function DistanceField({ label, value, onChange }: DistanceFieldProps) {
  return (
    <div>
      <div className="mb-2.5 flex items-baseline justify-between gap-4">
        <span className="text-small font-medium">{label}</span>
        <span className="num text-ui font-semibold">{sr.place.upTo(value)}</span>
      </div>
      <Slider
        label={label}
        value={value}
        min={1}
        max={20}
        describe={sr.place.upTo}
        onChange={onChange}
        ends={['1 km', '20 km']}
      />
    </div>
  );
}
