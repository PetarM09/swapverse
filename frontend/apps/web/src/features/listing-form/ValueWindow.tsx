import { formatDinars, valueWindow } from '@swapverse/domain';
import { sr } from '@swapverse/i18n';

const text = sr.wizard.terms;

type ValueWindowProps = { valueMinor: number; maxPayMinor: number; maxReceiveMinor: number | null };

function sentence(fromMinor: number | null, toMinor: number): string {
  if (fromMinor === null || fromMinor === 0) return text.windowUpTo(formatDinars(toMinor));
  if (fromMinor === toMinor) return text.windowExact(formatDinars(toMinor));
  return text.window(formatDinars(fromMinor), formatDinars(toMinor));
}

/** Between which values an item has to be, from both cash limits. */
export function ValueWindow({ valueMinor, maxPayMinor, maxReceiveMinor }: ValueWindowProps) {
  const { fromMinor, toMinor } = valueWindow(valueMinor, maxPayMinor, maxReceiveMinor);
  const from = fromMinor ?? 0;
  const margin = Math.max((toMinor - from) * 0.45, valueMinor * 0.15);
  const start = Math.max(0, from - margin);
  const place = (minor: number) => ((minor - start) / (toMinor + margin - start)) * 100;
  return (
    <div className="mt-4 rounded-2xl p-5 ring-1 ring-line ring-inset">
      <p className="num text-ui font-semibold" aria-live="polite">
        {sentence(fromMinor, toMinor)}
      </p>
      {fromMinor === toMinor && <p className="mt-1 text-small text-ink2">{text.windowExactHint}</p>}
      <div className="relative mt-7 h-1.5 rounded-full bg-track" aria-hidden>
        <span
          className="absolute inset-y-0 min-w-1.5 rounded-full bg-ti transition-[left,right] duration-180 motion-reduce:transition-none"
          style={{ left: `${place(from)}%`, right: `${100 - place(toMinor)}%` }}
        />
        <span
          className="absolute top-1/2 h-6 w-1 -translate-1/2 rounded-full bg-ink ring-2 ring-white transition-[left] duration-180 motion-reduce:transition-none"
          style={{ left: `${place(valueMinor)}%` }}
        />
      </div>
      <dl className="num mt-5 grid grid-cols-3 text-center text-note text-mute sm:text-small">
        {[
          [
            formatDinars(from),
            maxReceiveMinor === null
              ? text.noLimit
              : text.youReceive(formatDinars(maxReceiveMinor)),
          ],
          [formatDinars(valueMinor), text.yourItem],
          [formatDinars(toMinor), text.youPay(formatDinars(maxPayMinor))],
        ].map(([amount, label], i) => (
          <div key={i} className="flex flex-col-reverse first:text-left last:text-right">
            <dt>{label}</dt>
            <dd className="font-semibold text-ink">{amount}</dd>
          </div>
        ))}
      </dl>
    </div>
  );
}
