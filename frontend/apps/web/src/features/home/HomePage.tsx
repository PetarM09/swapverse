import { ArrowRightIcon, CheckIcon } from '@phosphor-icons/react';
import { findListingsOptions } from '@swapverse/api';
import { sr } from '@swapverse/i18n';
import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { content } from '../../app/layouts/content';
import { usePageTitle } from '../../app/usePageTitle';
import bicycle from '../../assets/objects/bicikl.webp';
import camera from '../../assets/objects/fotoaparat.webp';
import armchair from '../../assets/objects/fotelja.webp';
import guitar from '../../assets/objects/gitara.webp';
import recorder from '../../assets/objects/kasetofon.webp';
import step1 from '../../assets/objects/korak1.webp';
import step2 from '../../assets/objects/korak2.webp';
import step3 from '../../assets/objects/korak3.webp';
import circle from '../../assets/objects/krug.webp';
import suitcase from '../../assets/objects/kofer.webp';
import moka from '../../assets/objects/moka.webp';
import chess from '../../assets/objects/sah.webp';
import objects from '../../assets/objects/traka.webp';
import { LinkButton } from '../../ui/Button';
import { ListingGrid, ListingGridLoading } from '../listings/ListingGrid';
import { ExampleCircle } from './ExampleCircle';

const text = sr.home;
const stepImages = [step1, step2, step3];
const kinds = [
  ['bicikli', 'Bicikli', bicycle],
  ['muzika', 'Instrumenti', guitar],
  ['fotoaparati', 'Fotoaparati', camera],
  ['audio', 'Audio', recorder],
  ['igre-i-knjige', 'Igre i knjige', chess],
  ['namestaj', 'Nameštaj', armchair],
  ['odeca-i-torbe', 'Odeća i torbe', suitcase],
  ['kuhinja', 'Kuhinja', moka],
] as const;

/** Screens 01 and 88 */
export function HomePage() {
  usePageTitle(undefined);
  return (
    <>
      <section className="overflow-hidden bg-ground">
        <div className="relative mx-auto max-w-[1440px] px-5 pt-10 sm:px-8 lg:flex lg:min-h-[640px] lg:items-center lg:px-10 lg:pt-0 xl:min-h-[760px] xl:px-16">
          <div className="relative z-10 max-w-[520px]">
            <h1 className="t-40 sm:t-56 xl:t-80">{text.title}</h1>
            <p className="mt-5 text-body leading-relaxed text-ink2 lg:mt-7 lg:text-lead">
              {text.text}
            </p>
            <div className="mt-7 flex flex-wrap gap-3 lg:mt-9">
              <LinkButton to="/my/listings/new/item" size="xl">
                {text.publish}
              </LinkButton>
              <LinkButton to="/listings" size="xl" variant="outline">
                {text.browse}
              </LinkButton>
            </div>
          </div>
          <img
            src={circle}
            alt=""
            fetchPriority="high"
            className="-mx-4 mt-4 max-w-[calc(100%+2rem)] mix-blend-multiply lg:absolute lg:top-1/2 lg:right-0 lg:m-0 lg:w-[62%] lg:max-w-none lg:-translate-y-1/2"
          />
        </div>
      </section>

      <dl className="border-b border-line">
        <div className="mx-auto grid max-w-[1440px] grid-cols-2 lg:grid-cols-4">
          {text.facts.map(([value, label], i) => (
            <div
              key={value}
              className={`flex flex-col-reverse justify-end px-5 py-6 sm:px-8 lg:px-10 lg:py-9 xl:px-16 ${i % 2 ? 'border-l border-line' : ''} ${i > 1 ? 'border-t border-line lg:border-t-0' : ''} ${i === 2 ? 'lg:border-l' : ''}`}
            >
              <dt className="mt-1 text-small text-mute">{label}</dt>
              <dd className="t-24">{value}</dd>
            </div>
          ))}
        </div>
      </dl>

      <section
        className={`${content} grid items-center gap-12 py-16 lg:grid-cols-2 lg:gap-16 lg:py-28`}
      >
        <div>
          <h2 className="t-32 lg:t-48">{text.circleTitle}</h2>
          <p className="mt-5 max-w-[500px] text-body leading-relaxed text-ink2 lg:text-lead">
            {text.circleText}
          </p>
          <table className="mt-8 w-full max-w-[570px] border-separate border-spacing-0 overflow-hidden rounded-2xl text-left text-ui ring-1 ring-line">
            <thead className="bg-ground text-small text-mute">
              <tr>
                {[text.who, text.gives, text.gets].map((column) => (
                  <th key={column} scope="col" className="h-11 px-4 font-normal sm:px-5">
                    {column}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {text.example.map(([who, gives, gets]) => (
                <tr key={who} className="*:border-t *:border-line">
                  <th scope="row" className="h-14 px-4 font-semibold sm:px-5">
                    {who}
                  </th>
                  <td className="px-4 sm:px-5">{gives}</td>
                  <td className="px-4 font-semibold sm:px-5">
                    <span className="inline-flex items-center gap-2">
                      <CheckIcon size={16} className="text-ti" aria-hidden />
                      {gets}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <ExampleCircle />
      </section>

      <section className="bg-ground py-16 lg:py-28">
        <div className={content}>
          <h2 className="t-32 lg:t-48">{text.stepsTitle}</h2>
          <ol className="mt-8 grid gap-10 md:grid-cols-3 md:gap-6 lg:mt-12 lg:gap-8">
            {text.steps.map(([title, description], i) => (
              <li key={title}>
                <div className="rounded-3xl bg-white p-6 ring-1 ring-line ring-inset">
                  <img
                    src={stepImages[i]}
                    alt=""
                    loading="lazy"
                    className="aspect-[4/3] w-full object-contain"
                  />
                </div>
                <h3 className="t-24 mt-6">{title}</h3>
                <p className="mt-2.5 text-ui leading-relaxed text-ink2 lg:text-body">
                  {description}
                </p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className={`${content} pt-16 lg:pt-28`}>
        <SectionHead title={text.categoriesTitle} to="/categories" link={text.allCategories} />
        <div className="grid grid-cols-2 gap-3.5 sm:gap-5 lg:grid-cols-4">
          {kinds.map(([slug, name, image]) => (
            <Link
              key={slug}
              to={`/categories/${slug}`}
              className="group flex flex-col overflow-hidden rounded-3xl bg-well p-4 hover:bg-track/70 sm:p-5"
            >
              <span className="text-ui font-semibold sm:text-body">{name}</span>
              <img
                src={image}
                alt=""
                loading="lazy"
                className="mx-auto mt-2 h-28 object-contain mix-blend-multiply sm:h-44 lg:h-52"
              />
            </Link>
          ))}
        </div>
      </section>

      <FreshListings />

      <section className="mt-16 -mb-20 overflow-hidden bg-ti text-white lg:mt-28 lg:-mb-28">
        <div className="relative mx-auto flex max-w-[1440px] flex-col sm:min-h-[420px] sm:justify-center lg:min-h-[540px]">
          <img
            src={objects}
            alt=""
            loading="lazy"
            className="order-2 h-64 w-full object-cover object-right sm:absolute sm:inset-0 sm:h-full"
          />
          <div className="relative px-5 pt-14 sm:px-8 sm:py-14 lg:px-10 xl:px-16">
            <h2 className="t-32 max-w-[420px] lg:t-56">{text.lastTitle}</h2>
            <p className="mt-4 max-w-[380px] text-body leading-relaxed text-white/85 lg:text-lead">
              {text.lastText}
            </p>
            <LinkButton to="/my/listings/new/item" variant="white" size="xl" className="mt-8">
              {text.publish}
            </LinkButton>
          </div>
        </div>
      </section>
    </>
  );
}

function SectionHead({ title, to, link }: { title: string; to: string; link: ReactNode }) {
  return (
    <div className="mb-7 flex items-center justify-between gap-4 lg:mb-10">
      <h2 className="t-32 lg:t-48">{title}</h2>
      <LinkButton to={to} variant="outline">
        {link}
        <ArrowRightIcon size={17} aria-hidden />
      </LinkButton>
    </div>
  );
}

/** Left out when there is nothing to show; the page works without it. */
function FreshListings() {
  const { data, isError } = useQuery(findListingsOptions({ query: { size: 8 } }));
  if (isError || data?.items.length === 0) return null;
  return (
    <section className={`${content} pt-16 lg:pt-28`}>
      <SectionHead title={text.freshTitle} to="/listings" link={text.allListings} />
      {data ? <ListingGrid listings={data.items} /> : <ListingGridLoading count={8} />}
    </section>
  );
}
