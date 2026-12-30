import type { ReactNode } from 'react';

export function Card({ className = '', children }: { className?: string; children: ReactNode }) {
  return (
    <div className={`rounded-3xl bg-white ring-1 ring-line ring-inset ${className}`}>
      {children}
    </div>
  );
}
