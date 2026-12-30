import { sr } from '@swapverse/i18n';
import { Link } from 'react-router';
import { Logo } from '../../ui/Logo';

const text = sr.footer;
const links = [
  { to: '/listings', label: text.all },
  { to: '/categories', label: text.categories },
  { to: '/my/listings/new/item', label: text.publish },
];

export function Footer({ className = '' }: { className?: string }) {
  return (
    <footer className={`mt-20 bg-navy text-white lg:mt-28 ${className}`}>
      <div className="mx-auto max-w-[1440px] px-5 pt-12 pb-8 sm:px-8 lg:px-10 lg:pt-16 xl:px-16">
        <div className="flex flex-col gap-10 sm:flex-row sm:justify-between">
          <div>
            <Logo on="dark" className="h-[34px]" />
            <p className="mt-5 max-w-[320px] text-ui leading-relaxed text-white/70">{text.claim}</p>
          </div>
          <nav aria-label={text.exchange} className="sm:w-56">
            <p className="mb-3 text-ui font-semibold">{text.exchange}</p>
            {links.map(({ to, label }) => (
              <Link
                key={to}
                to={to}
                className="block rounded-xs py-1.5 text-ui text-white/70 hover:text-white focus-visible:outline-white"
              >
                {label}
              </Link>
            ))}
          </nav>
        </div>
        <div className="mt-12 flex flex-wrap justify-between gap-x-8 gap-y-2 border-t border-white/12 pt-6 text-small text-white/60">
          <span>{text.note}</span>
          <span>{text.places}</span>
        </div>
      </div>
    </footer>
  );
}
