import { WarningCircleIcon } from '@phosphor-icons/react';
import { useId, type ComponentProps } from 'react';

type TextAreaProps = ComponentProps<'textarea'> & { label: string; note?: string; error?: string };

export function TextArea({ label, note, error, className, ...area }: TextAreaProps) {
  const id = useId();
  const border = error
    ? 'ring-2 ring-tom'
    : 'ring-1 ring-edge hover:ring-ctl focus:ring-2 focus:ring-ti';
  return (
    <div className={className}>
      <div className="mb-1.5 flex items-baseline justify-between gap-4 text-small">
        <label htmlFor={id} className="font-medium">
          {label}
        </label>
        {note && <span className="num text-note text-mute">{note}</span>}
      </div>
      <textarea
        id={id}
        rows={4}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        className={`block w-full resize-y rounded-lg bg-white px-3.5 py-3 text-ui leading-relaxed outline-none ring-inset placeholder:text-mute ${border}`}
        {...area}
      />
      {error && (
        <p
          id={`${id}-error`}
          className="mt-2 flex items-center gap-1.5 text-small font-medium text-tom-dark"
        >
          <WarningCircleIcon size={16} weight="fill" className="shrink-0" aria-hidden />
          {error}
        </p>
      )}
    </div>
  );
}
