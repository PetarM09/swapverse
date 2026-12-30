import { CaretLeftIcon, CaretRightIcon } from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { Link } from 'react-router';

type PaginationProps = {
  /** From 0, as on the server. */
  page: number;
  pages: number;
  linkTo: (page: number) => string;
};

/** The first, the last and the ones around this one; a gap is null. */
function shown(page: number, pages: number): (number | null)[] {
  const near = [0, page - 1, page, page + 1, pages - 1].filter((n) => n >= 0 && n < pages);
  const unique = [...new Set(near)].sort((a, b) => a - b);
  return unique.flatMap((n, i) => (i > 0 && n - (unique[i - 1] ?? 0) > 1 ? [null, n] : [n]));
}

export function Pagination({ page, pages, linkTo }: PaginationProps) {
  if (pages <= 1) return null;
  const box = 'inline-flex size-11 items-center justify-center rounded-lg';
  return (
    <nav
      aria-label={sr.common.pages}
      className="num mt-14 flex items-center justify-center gap-1 text-ui"
    >
      {page > 0 && (
        <Link
          to={linkTo(page - 1)}
          aria-label={sr.common.previousPage}
          className={`${box} hover:bg-ground`}
        >
          <CaretLeftIcon size={17} aria-hidden />
        </Link>
      )}
      {shown(page, pages).map((n, i) =>
        n === null ? (
          <span key={`gap-${i}`} className={`${box} text-mute`} aria-hidden>
            …
          </span>
        ) : (
          <Link
            key={n}
            to={linkTo(n)}
            aria-label={sr.common.page(n + 1)}
            aria-current={n === page ? 'page' : undefined}
            className={`${box} ${n === page ? 'bg-ink font-semibold text-white' : 'text-ink2 hover:bg-ground'}`}
          >
            {n + 1}
          </Link>
        ),
      )}
      {page < pages - 1 && (
        <Link
          to={linkTo(page + 1)}
          aria-label={sr.common.nextPage}
          className={`${box} hover:bg-ground`}
        >
          <CaretRightIcon size={17} aria-hidden />
        </Link>
      )}
    </nav>
  );
}
