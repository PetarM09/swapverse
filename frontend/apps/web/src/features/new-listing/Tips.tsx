import { CheckCircleIcon } from '@phosphor-icons/react';

export function Tips({ tipsTitle, tips }: { tipsTitle: string; tips: readonly string[] }) {
  return (
    <section className="mt-10">
      <h2 className="text-lead font-semibold">{tipsTitle}</h2>
      <ul className="mt-3 divide-y divide-track">
        {tips.map((tip) => (
          <li key={tip} className="flex gap-3 py-3 text-ui text-ink2">
            <CheckCircleIcon size={20} className="mt-0.5 shrink-0 text-ti" aria-hidden />
            {tip}
          </li>
        ))}
      </ul>
    </section>
  );
}
