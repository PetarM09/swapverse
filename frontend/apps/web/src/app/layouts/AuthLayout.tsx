import type { ReactNode } from 'react';
import { Logo } from '../../ui/Logo';

type AuthLayoutProps = {
  /** 3D scene. On the phone it is a strip above the form, on the desktop the right half. */
  scene: string;
  statement: string;
  footer: ReactNode;
  children: ReactNode;
};

export function AuthLayout({ scene, statement, footer, children }: AuthLayoutProps) {
  return (
    <div className="flex min-h-dvh flex-col lg:flex-row-reverse">
      <aside className="relative h-[316px] shrink-0 overflow-hidden bg-ti lg:h-auto lg:w-1/2">
        <img
          src={scene}
          alt=""
          className="absolute inset-0 size-full object-cover object-[50%_61%] sm:object-[50%_31%] lg:object-center"
        />
        <Logo on="blue" className="absolute top-2 left-5 h-[29px] lg:hidden" />
        <p className="absolute top-16 left-16 hidden max-w-[460px] t-40 text-white lg:block">
          {statement}
        </p>
      </aside>
      <main className="relative -mt-[22px] flex flex-1 flex-col rounded-t-[22px] bg-white px-5 pt-7 pb-9 lg:mt-0 lg:rounded-none lg:px-16 lg:pt-8">
        <Logo className="hidden h-[35px] self-start lg:block" />
        <div className="mx-auto w-full max-w-[432px] lg:my-auto">{children}</div>
        <p className="mt-5 text-center text-ui text-ink2 lg:mt-0 lg:text-mute">{footer}</p>
      </main>
    </div>
  );
}
