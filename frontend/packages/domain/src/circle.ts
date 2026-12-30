const point = (centre: number, radius: number, degrees: number) => {
  const angle = (degrees * Math.PI) / 180;
  return `${(centre + radius * Math.cos(angle)).toFixed(2)} ${(centre + radius * Math.sin(angle)).toFixed(2)}`;
};

/** Paths of a ring cut into equal parts, one per person. The first one is at the bottom: that is you. */
export function ringSegments(parts: number, size: number, width: number, gap: number): string[] {
  const centre = size / 2;
  const outer = size / 2;
  const inner = outer - width;
  const cut = (radius: number) => (Math.asin(gap / 2 / radius) * 180) / Math.PI;
  const large = 360 / parts > 180 ? 1 : 0;
  return Array.from({ length: parts }, (_, i) => {
    const from = 90 - 180 / parts + (i * 360) / parts;
    const to = from + 360 / parts;
    return [
      `M${point(centre, outer, from + cut(outer))}`,
      `A${outer} ${outer} 0 ${large} 1 ${point(centre, outer, to - cut(outer))}`,
      `L${point(centre, inner, to - cut(inner))}`,
      `A${inner} ${inner} 0 ${large} 0 ${point(centre, inner, from + cut(inner))}Z`,
    ].join('');
  });
}
