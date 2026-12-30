import type { ReactNode } from 'react';

type EmptyStateProps = { title: string; text: string; image: string; children?: ReactNode };

export function EmptyState({ title, text, image, children }: EmptyStateProps) {
  return (
    <section className="grid items-center gap-6 overflow-hidden rounded-3xl bg-well p-6 sm:p-10 lg:min-h-[480px] lg:grid-cols-2 lg:p-14">
      <div className="order-2 lg:order-1">
        <h2 className="t-32 lg:t-48">{title}</h2>
        <p className="mt-4 max-w-[440px] text-body leading-relaxed text-ink2 lg:mt-5 lg:text-lead">
          {text}
        </p>
        {children && <div className="mt-7 flex flex-wrap gap-3">{children}</div>}
      </div>
      <img
        src={image}
        alt=""
        className="order-1 mx-auto h-48 object-contain lg:order-2 lg:h-[360px]"
      />
    </section>
  );
}
