import { sr } from '@swapverse/i18n';
import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { Button } from '../../ui/Button';
import { Logo } from '../../ui/Logo';
import { Ring } from '../../ui/Ring';
import { STEPS, type Step } from './steps';

const text = sr.wizard;

type WizardLayoutProps = {
  step: Step;
  onLeave: () => void;
  leaving: boolean;
  /** Beside the form, only on wide screens. */
  aside: ReactNode;
  children: ReactNode;
};

export function WizardLayout({ step, onLeave, leaving, aside, children }: WizardLayoutProps) {
  const index = STEPS.indexOf(step);
  const complete = step === 'review';
  return (
    <div className="flex min-h-dvh flex-col">
      <header className="flex h-16 shrink-0 items-center justify-between gap-4 border-b border-line px-5 sm:px-8 lg:h-[72px] lg:px-10 xl:px-16">
        <Link to="/" className="hidden rounded-sm sm:block">
          <Logo className="h-[29px] lg:h-[33px]" />
        </Link>
        <div className="flex items-center gap-3 text-small">
          <Ring
            parts={text.steps.map((_, i) => i < index + (complete ? 0 : 1))}
            size={32}
            width={6}
          />
          <span className="font-semibold lg:hidden">
            {complete ? text.complete : text.progress(index + 1)}
          </span>
          {complete ? (
            <span className="hidden font-semibold lg:block">{text.complete}</span>
          ) : (
            <ol className="hidden gap-6 lg:flex">
              {text.steps.map((name, i) => (
                <li
                  key={name}
                  aria-current={i === index ? 'step' : undefined}
                  className={i === index ? 'font-semibold' : i < index ? 'text-ink2' : 'text-mute'}
                >
                  {name}
                </li>
              ))}
            </ol>
          )}
        </div>
        <Button variant="outline" size="sm" className="lg:h-11" loading={leaving} onClick={onLeave}>
          {text.leave}
        </Button>
      </header>
      <div className="flex-1 xl:grid xl:grid-cols-[minmax(0,1fr)_560px]">
        <main className="mx-auto flex w-full max-w-[760px] flex-col px-5 pt-8 sm:px-8 lg:pt-14 xl:mx-0 xl:max-w-none xl:pr-24 xl:pl-16">
          {children}
        </main>
        <aside className="hidden bg-ground px-14 pt-14 pb-14 xl:block">{aside}</aside>
      </div>
    </div>
  );
}
