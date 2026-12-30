import { sr } from '@swapverse/i18n';
import { LinkButton } from '../ui/Button';
import { Ring } from '../ui/Ring';
import { usePageTitle } from './usePageTitle';

const text = sr.notFound;

/** Screen 66 */
export function NotFoundPage() {
  usePageTitle(text.title);
  return (
    <section className="-mb-20 flex flex-col items-center bg-navy px-5 py-20 text-center text-white lg:-mb-28 lg:py-28">
      <div
        className="flex items-center gap-2 text-[120px] leading-none font-semibold lg:text-[220px]"
        aria-hidden
      >
        4
        <Ring
          parts={[true, true, false, true]}
          size={150}
          width={34}
          onDark
          className="lg:size-[230px]"
        />
        4
      </div>
      <h1 className="t-32 mt-10 lg:t-40">{text.title}</h1>
      <p className="mt-3 text-lead text-white/75">{text.text}</p>
      <div className="mt-8 flex flex-wrap justify-center gap-3">
        <LinkButton to="/listings" variant="white" size="lg">
          {text.listings}
        </LinkButton>
        <LinkButton to="/" variant="glass" size="lg">
          {text.home}
        </LinkButton>
      </div>
    </section>
  );
}
