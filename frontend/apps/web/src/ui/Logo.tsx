import { sr } from '@swapverse/i18n';
import logo from '../assets/logo/logo.svg';
import logoOnBlue from '../assets/logo/logo-on-blue.svg';
import logoOnDark from '../assets/logo/logo-on-dark.svg';

const files = { light: logo, dark: logoOnDark, blue: logoOnBlue };

type LogoProps = { on?: keyof typeof files; className?: string };

/** Set the height with a class. The width follows. */
export function Logo({ on = 'light', className }: LogoProps) {
  return <img src={files[on]} alt={sr.common.brand} className={className} />;
}
