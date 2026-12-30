import { sr } from '@swapverse/i18n';
import { Outlet, ScrollRestoration } from 'react-router';
import { useAccount } from '../useAccount';
import { BottomNav } from './BottomNav';
import { Footer } from './Footer';
import { Header } from './Header';

/** Every page with the menu: on top of a computer screen, at the bottom of a phone. */
export function PageLayout() {
  const { account } = useAccount();
  return (
    <div className="flex min-h-dvh flex-col">
      <a
        href="#content"
        className="sr-only z-50 rounded-lg bg-ti px-4 py-3 text-white focus:not-sr-only focus:fixed focus:top-3 focus:left-3"
      >
        {sr.navigation.skip}
      </a>
      <Header account={account} />
      <main id="content" className="flex-1">
        <Outlet />
      </main>
      <Footer className={account ? 'pb-[84px] lg:pb-0' : ''} />
      {account && <BottomNav />}
      <ScrollRestoration />
    </div>
  );
}
