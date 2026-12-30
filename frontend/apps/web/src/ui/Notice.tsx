import { CheckCircleIcon, ClockIcon, InfoIcon, WarningCircleIcon } from '@phosphor-icons/react';
import type { ReactNode } from 'react';

const tones = {
  error: { icon: WarningCircleIcon, look: 'bg-tom-soft text-tom-dark' },
  waiting: { icon: ClockIcon, look: 'bg-sun-soft text-sun-dark' },
  success: { icon: CheckCircleIcon, look: 'bg-mint-soft text-mint-dark' },
  info: { icon: InfoIcon, look: 'bg-ti-soft text-ti-dark' },
};

type NoticeProps = { tone: keyof typeof tones; className?: string; children: ReactNode };

/** A message that belongs to the page, for example above a form. */
export function Notice({ tone, className = '', children }: NoticeProps) {
  const { icon: ToneIcon, look } = tones[tone];
  return (
    <div
      role={tone === 'error' ? 'alert' : 'status'}
      className={`flex items-start gap-3 rounded-lg px-4 py-3.5 text-ui leading-snug font-medium ${look} ${className}`}
    >
      <ToneIcon size={20} weight="fill" className="shrink-0" aria-hidden />
      <p>{children}</p>
    </div>
  );
}
