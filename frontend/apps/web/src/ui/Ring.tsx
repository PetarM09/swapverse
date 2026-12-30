import { ringSegments } from '@swapverse/domain';

type RingProps = {
  /** One per part, starting from the bottom: is it filled. */
  parts: boolean[];
  size: number;
  width: number;
  onDark?: boolean;
  className?: string;
};

/** A small circle that fills up, for steps and for people who accepted. Text next to it says the same. */
export function Ring({ parts, size, width, onDark = false, className = '' }: RingProps) {
  const [full, empty] = onDark ? ['fill-white', 'fill-white/25'] : ['fill-ti', 'fill-wait'];
  return (
    <svg
      width={size}
      height={size}
      viewBox={`0 0 ${size} ${size}`}
      className={`shrink-0 ${className}`}
      aria-hidden
    >
      {ringSegments(parts.length, size, width, Math.max(1.6, size * 0.05)).map((path, i) => (
        <path key={path} d={path} className={parts[i] ? full : empty} />
      ))}
    </svg>
  );
}
