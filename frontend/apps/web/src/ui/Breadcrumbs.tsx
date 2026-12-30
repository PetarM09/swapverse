import { CaretRightIcon } from '@phosphor-icons/react';
import { Fragment } from 'react';
import { Link } from 'react-router';

/** The last one is the page itself and has no address. */
export function Breadcrumbs({ items }: { items: { label: string; to?: string }[] }) {
  return (
    <nav aria-label="Putanja" className="flex flex-wrap items-center gap-2 text-small text-mute">
      {items.map(({ label, to }, i) => (
        <Fragment key={to ?? label}>
          {i > 0 && <CaretRightIcon size={12} aria-hidden />}
          {to ? (
            <Link to={to} className="rounded-xs hover:text-ink hover:underline">
              {label}
            </Link>
          ) : (
            <span aria-current="page" className="max-w-[42ch] truncate text-ink">
              {label}
            </span>
          )}
        </Fragment>
      ))}
    </nav>
  );
}
