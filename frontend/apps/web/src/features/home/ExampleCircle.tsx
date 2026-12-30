import { sr } from '@swapverse/i18n';
import bicycle from '../../assets/objects/bicikl.webp';
import camera from '../../assets/objects/fotoaparat.webp';
import guitar from '../../assets/objects/gitara.webp';
import recorder from '../../assets/objects/kasetofon.webp';

const text = sr.home;

/** Clockwise from the bottom, in per cent of the picture. */
const items = [
  { image: bicycle, who: sr.common.you, at: 'left-1/2 top-[86%]', you: true },
  { image: guitar, who: 'Stefan', at: 'left-[14%] top-1/2', you: false },
  { image: recorder, who: 'Ana', at: 'left-1/2 top-[14%]', you: false },
  { image: camera, who: 'Luka', at: 'left-[86%] top-1/2', you: false },
];

/** Between two items, from one that is given to the person who gets it. */
const arrows = [
  'M 136.9 329.4 A 144 144 0 0 1 72.9 267.6',
  'M 70.6 136.9 A 144 144 0 0 1 132.4 72.9',
  'M 263.1 70.6 A 144 144 0 0 1 327.1 132.4',
  'M 329.4 263.1 A 144 144 0 0 1 267.6 327.1',
];

/** The table next to it says the same in words. */
export function ExampleCircle() {
  return (
    <div aria-hidden className="relative mx-auto aspect-square w-full max-w-[560px]">
      <svg viewBox="0 0 400 400" className="absolute inset-0 size-full fill-none stroke-ti">
        <defs>
          <marker
            id="tip"
            viewBox="0 0 10 10"
            refX="6"
            refY="5"
            markerWidth="4.4"
            markerHeight="4.4"
            orient="auto"
          >
            <path d="M0 0 10 5 0 10z" className="fill-ti stroke-none" />
          </marker>
        </defs>
        {arrows.map((arrow) => (
          <path key={arrow} d={arrow} strokeWidth="4" markerEnd="url(#tip)" />
        ))}
      </svg>
      {items.map(({ image, who, at, you }) => (
        <div key={who} className={`absolute w-[25%] -translate-1/2 ${at}`}>
          <div className="aspect-square overflow-hidden rounded-full bg-well">
            <img
              src={image}
              alt=""
              className="size-full object-contain p-[12%] mix-blend-multiply"
            />
          </div>
          <span
            className={`absolute -bottom-1 left-1/2 -translate-x-1/2 rounded-full px-3 py-1 text-note font-semibold ring-3 ring-white ${you ? 'bg-ti text-white' : 'bg-track text-ink'}`}
          >
            {who}
          </span>
        </div>
      ))}
      <div className="absolute top-1/2 left-1/2 w-[42%] -translate-1/2 text-center">
        <p className="text-ui leading-snug font-semibold sm:text-title">{text.circleCentre}</p>
        <p className="mt-1.5 hidden text-small text-mute sm:block">{text.circleNote}</p>
      </div>
    </div>
  );
}
