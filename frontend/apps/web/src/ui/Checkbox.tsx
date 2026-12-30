import { CheckIcon } from '@phosphor-icons/react';
import type { ComponentProps } from 'react';

type CheckboxProps = Omit<ComponentProps<'input'>, 'type'> & { label: string };

/** The whole row reacts to a tap. The negative margin keeps it 44 px tall without moving the layout. */
export function Checkbox({ label, className = '', ...input }: CheckboxProps) {
  return (
    <label
      className={`-my-[11px] inline-flex cursor-pointer items-center gap-3 py-[11px] ${className}`}
    >
      <span className="relative flex size-5 shrink-0">
        <input
          type="checkbox"
          className="peer size-5 cursor-pointer appearance-none rounded-xs bg-white ring-[1.5px] ring-ctl ring-inset checked:bg-ti checked:ring-0"
          {...input}
        />
        <CheckIcon
          size={13}
          weight="bold"
          className="pointer-events-none absolute inset-0 m-auto hidden text-white peer-checked:block"
          aria-hidden
        />
      </span>
      {label}
    </label>
  );
}
