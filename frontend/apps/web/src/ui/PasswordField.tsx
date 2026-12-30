import { EyeIcon, EyeSlashIcon, LockSimpleIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { useState } from 'react';
import { TextField, type TextFieldProps } from './TextField';

export function PasswordField(props: Omit<TextFieldProps, 'type' | 'icon' | 'trailing'>) {
  const [visible, setVisible] = useState(false);
  const Eye = visible ? EyeSlashIcon : EyeIcon;

  return (
    <TextField
      {...props}
      type={visible ? 'text' : 'password'}
      icon={LockSimpleIcon}
      trailing={
        <button
          type="button"
          aria-label={sr.passwordField.show}
          aria-pressed={visible}
          onClick={() => setVisible(!visible)}
          className="-mr-[13px] flex size-11 shrink-0 items-center justify-center rounded-lg text-mute hover:text-ink"
        >
          <Eye size={18} aria-hidden />
        </button>
      }
    />
  );
}
