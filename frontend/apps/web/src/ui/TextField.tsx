import { WarningCircleIcon, type Icon } from '@phosphor-icons/react';
import { useId, type ComponentProps, type ReactNode } from 'react';

export type TextFieldProps = ComponentProps<'input'> & {
  label: string;
  icon?: Icon;
  help?: string;
  error?: string;
  /** Sits inside the field, on the right. */
  trailing?: ReactNode;
};

export function TextField({
  label,
  icon: FieldIcon,
  help,
  error,
  trailing,
  className,
  ...input
}: TextFieldProps) {
  const id = useId();
  const noteId = `${id}-note`;
  const border = error
    ? 'ring-2 ring-tom'
    : 'ring-1 ring-edge hover:ring-ctl focus-within:ring-2 focus-within:ring-ti';

  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-small font-medium">
        {label}
      </label>
      <div
        className={`flex h-12 items-center gap-2.5 rounded-lg bg-white px-3.5 text-ui ring-inset ${border}`}
      >
        {FieldIcon && <FieldIcon size={19} className="shrink-0 text-mute" aria-hidden />}
        <input
          id={id}
          aria-invalid={error ? true : undefined}
          aria-describedby={error || help ? noteId : undefined}
          className="h-full min-w-0 flex-1 bg-transparent outline-none placeholder:text-mute"
          {...input}
        />
        {trailing}
      </div>
      {error ? (
        <p
          id={noteId}
          className="mt-2 flex items-center gap-1.5 text-small font-medium text-tom-dark"
        >
          <WarningCircleIcon size={16} weight="fill" className="shrink-0" aria-hidden />
          {error}
        </p>
      ) : (
        help && (
          <p id={noteId} className="mt-1.5 text-small leading-snug text-mute">
            {help}
          </p>
        )
      )}
    </div>
  );
}
