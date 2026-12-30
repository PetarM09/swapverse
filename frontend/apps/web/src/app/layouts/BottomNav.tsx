import {
  HeartIcon,
  MagnifyingGlassIcon,
  PackageIcon,
  PlusIcon,
  SquaresFourIcon,
} from '@phosphor-icons/react';
import { sr } from '@swapverse/i18n';
import { Link, NavLink } from 'react-router';

const text = sr.navigation;
const pages = [
  { to: '/listings', label: text.listings, icon: MagnifyingGlassIcon },
  { to: '/categories', label: text.categories, icon: SquaresFourIcon },
  null,
  { to: '/my/listings', label: text.myListings, icon: PackageIcon },
  { to: '/my/wishes', label: text.wishes, icon: HeartIcon },
] as const;

export function BottomNav() {
  return (
    <nav
      aria-label={text.main}
      className="fixed inset-x-0 bottom-0 z-30 grid h-[72px] grid-cols-5 border-t border-line bg-white px-1.5 pb-[env(safe-area-inset-bottom)] lg:hidden"
    >
      {pages.map((page) =>
        page === null ? (
          <div key="new" className="flex items-center justify-center">
            <Link
              to="/my/listings/new/item"
              aria-label={text.newListing}
              className="flex h-[46px] w-[50px] items-center justify-center rounded-xl bg-ti text-white active:bg-ti-press"
            >
              <PlusIcon size={23} aria-hidden />
            </Link>
          </div>
        ) : (
          <NavLink key={page.to} to={page.to} className="rounded-lg">
            {({ isActive }) => (
              <span
                className={`flex h-full flex-col items-center justify-center gap-1 text-tag ${isActive ? 'font-semibold text-ti' : 'text-ink2'}`}
              >
                <page.icon size={24} weight={isActive ? 'fill' : 'regular'} aria-hidden />
                {page.label}
              </span>
            )}
          </NavLink>
        ),
      )}
    </nav>
  );
}
