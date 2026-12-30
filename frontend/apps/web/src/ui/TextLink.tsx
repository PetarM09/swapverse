import { Link, type LinkProps } from 'react-router';

export function TextLink(props: Omit<LinkProps, 'className'>) {
  return <Link className="rounded-xs font-medium text-ti hover:underline" {...props} />;
}
