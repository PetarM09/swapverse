import { Switch as Base } from '@base-ui/react/switch';

type SwitchProps = {
  label: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
  disabled?: boolean;
};

export function Switch({ label, checked, onChange, disabled }: SwitchProps) {
  return (
    <Base.Root
      aria-label={label}
      checked={checked}
      disabled={disabled}
      onCheckedChange={(next) => onChange(next)}
      className="relative inline-flex h-6 w-[42px] shrink-0 cursor-pointer items-center rounded-full bg-ctl p-[3px] transition-colors duration-120 after:absolute after:-inset-2.5 data-checked:bg-ti data-disabled:opacity-50"
    >
      <Base.Thumb className="size-[18px] rounded-full bg-white transition-transform duration-120 data-checked:translate-x-[18px]" />
    </Base.Root>
  );
}
