import { getMatchesOptions, getMyListingOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { usePageTitle } from '../../app/usePageTitle';
import { LinkButton } from '../../ui/Button';
import { ItemImage } from '../../ui/ItemImage';
import { Logo } from '../../ui/Logo';

const text = sr.wizard.published;

/** Screen 35 */
export function PublishedPage() {
  usePageTitle(text.title);
  const id = Number(useParams().id);
  const { data } = useQuery(getMyListingOptions({ path: { id } }));
  const { data: matches } = useQuery(getMatchesOptions({ path: { id }, query: { size: 0 } }));
  return (
    <div className="flex min-h-dvh flex-col bg-navy text-white">
      <header className="flex h-16 items-center px-5 sm:px-8 lg:h-[88px] lg:px-16">
        <Link to="/" className="rounded-sm focus-visible:outline-white">
          <Logo on="dark" className="h-[29px] lg:h-[33px]" />
        </Link>
      </header>
      <main className="mx-auto grid w-full max-w-[1440px] flex-1 items-center gap-10 px-5 pb-14 sm:px-8 lg:grid-cols-2 lg:px-16">
        <div className="order-2 lg:order-1">
          <h1 className="t-40 lg:t-64">{text.title}</h1>
          <p className="mt-5 max-w-[440px] text-body leading-relaxed text-white/75 lg:text-lead">
            {matches && matches.total > 0 && `${sr.matches.alreadyFits(matches.total)} `}
            {text.text}
          </p>
          <div className="mt-8 flex flex-wrap gap-3">
            <LinkButton to={`/my/listings/${id}`} variant="white" size="xl">
              {text.open}
            </LinkButton>
            <LinkButton to="/my/listings/new/item" variant="glass" size="xl">
              {text.another}
            </LinkButton>
          </div>
        </div>
        <div className="relative order-1 mx-auto flex aspect-square w-full max-w-[300px] items-center justify-center lg:order-2 lg:max-w-[540px]">
          {['size-full', 'size-[76%]'].map((size) => (
            <span
              key={size}
              className={`absolute rounded-full ring-1 ring-ti-bright/30 motion-safe:animate-pulse ${size}`}
            />
          ))}
          <ItemImage
            photo={data?.photos[0]}
            alt={data?.title ?? ''}
            large
            className="size-[52%] rounded-4xl ring-4 ring-ti-bright"
          />
        </div>
      </main>
    </div>
  );
}
