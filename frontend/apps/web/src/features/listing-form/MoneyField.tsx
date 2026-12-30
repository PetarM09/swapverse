import { tidyDinars } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';
import { TextField, type TextFieldProps } from '../../ui/TextField';

type MoneyFieldProps = Omit<TextFieldProps, 'value' | 'onChange' | 'trailing' | 'inputMode'> & {
  value: string;
  onChange: (value: string) => void;
};

/** Whole dinars. The dots appear while typing. */
export function MoneyField({ onChange, ...field }: MoneyFieldProps) {
  return (
    <TextField
      {...field}
      inputMode="numeric"
      autoComplete="off"
      onChange={(event) => onChange(tidyDinars(event.target.value))}
      trailing={<span className="text-small text-mute">{sr.common.din}</span>}
    />
  );
}
