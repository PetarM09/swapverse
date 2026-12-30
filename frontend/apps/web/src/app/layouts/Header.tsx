import { Menu } from '@base-ui/react/menu';
import { PlusIcon, SignOutIcon, UserIcon } from '@phosphor-icons/react';
import { signOutMutation, type Profile } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useMutation } from '@tanstack/react-query';
import { Link, NavLink, useNavigate } from 'react-router';
import { Avatar } from '../../ui/Avatar';
import { LinkButton } from '../../ui/Button';
import { Logo } from '../../ui/Logo';
import { queryClient } from '../queryClient';

const text = sr.navigation;
const pages = [
  { to: '/listings', label: text.listings },
  { to: '/categories', label: text.categories },
];
const myPages = [
  { to: '/my/listings', label: text.myListings },
  { to: '/my/wishes', label: text.wishes },
];

export function Header({ account }: { account: Profile | null }) {
  return (
    <header className="border-b border-line bg-white">
      <div className="mx-auto flex h-16 max-w-[1440px] items-center px-5 sm:px-8 lg:h-[72px] lg:px-10 xl:px-16">
        <Link to="/" className="rounded-sm">
          <Logo className="h-[29px] lg:h-[33px]" />
        </Link>
        <nav aria-label={text.main} className="ml-12 hidden h-full gap-7 text-ui lg:flex">
          {[...pages, ...(account ? myPages : [])].map(({ to, label }) => (
            <NavLink
              key={to}
              to={to}
              className="relative inline-flex h-full items-center text-ink2 hover:text-ink aria-[current=page]:font-semibold aria-[current=page]:text-ink aria-[current=page]:after:absolute aria-[current=page]:after:inset-x-0 aria-[current=page]:after:-bottom-px aria-[current=page]:after:h-0.5 aria-[current=page]:after:bg-ti"
            >
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="ml-auto flex items-center gap-2">
          {account ? (
            <>
              <LinkButton to="/my/listings/new/item" icon={PlusIcon} className="max-lg:hidden">
                {text.newListing}
              </LinkButton>
              <AccountMenu account={account} />
            </>
          ) : (
            <>
              <LinkButton to="/sign-in" variant="ghost">
                {text.signIn}
              </LinkButton>
              <LinkButton to="/sign-up" className="max-sm:hidden">
                {text.signUp}
              </LinkButton>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

function AccountMenu({ account }: { account: Profile }) {
  const navigate = useNavigate();
  const signOut = useMutation({
    ...signOutMutation(),
    onSuccess: async () => {
      await navigate('/');
      await queryClient.resetQueries();
    },
  });
  const item =
    'flex h-11 cursor-pointer items-center gap-3 rounded-lg px-3 text-ui outline-none data-highlighted:bg-ground';
  return (
    <Menu.Root>
      <Menu.Trigger aria-label={text.accountMenu} className="ml-2 cursor-pointer rounded-full">
        <Avatar person={account} you />
      </Menu.Trigger>
      <Menu.Portal>
        <Menu.Positioner align="end" sideOffset={8} className="z-50 outline-none">
          <Menu.Popup className="w-72 rounded-2xl bg-white p-2 shadow-pop ring-1 ring-line outline-none">
            <div className="px-3 pt-2 pb-3">
              <p className="truncate font-semibold">
                {account.firstName} {account.lastName}
              </p>
              <p className="truncate text-small text-mute">{account.email}</p>
            </div>
            <Menu.Item className={item} onClick={() => void navigate('/me/edit')}>
              <UserIcon size={19} aria-hidden />
              {text.profile}
            </Menu.Item>
            <Menu.Item className={item} onClick={() => signOut.mutate({})}>
              <SignOutIcon size={19} aria-hidden />
              {text.signOut}
            </Menu.Item>
          </Menu.Popup>
        </Menu.Positioner>
      </Menu.Portal>
    </Menu.Root>
  );
}
