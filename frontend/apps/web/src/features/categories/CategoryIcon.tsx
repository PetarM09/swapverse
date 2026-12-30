import {
  ArmchairIcon,
  BackpackIcon,
  BicycleIcon,
  BinocularsIcon,
  BookIcon,
  CameraIcon,
  CassetteTapeIcon,
  CoffeeIcon,
  CookingPotIcon,
  DeviceMobileIcon,
  DiceFiveIcon,
  GameControllerIcon,
  GuitarIcon,
  HeadphonesIcon,
  LampIcon,
  LaptopIcon,
  MusicNoteIcon,
  SneakerIcon,
  SuitcaseIcon,
  TagIcon,
  TentIcon,
  TShirtIcon,
  VinylRecordIcon,
  WatchIcon,
  type Icon,
} from '@phosphor-icons/react';
import { createElement } from 'react';
import { pathTo, useCategories } from './categories';

/** By kind, and by group for kinds without their own. */
const icons: Record<string, Icon> = {
  'bicikli-i-sport': BicycleIcon,
  kampovanje: TentIcon,
  muzika: MusicNoteIcon,
  gitare: GuitarIcon,
  audio: CassetteTapeIcon,
  'foto-i-video': CameraIcon,
  dvogledi: BinocularsIcon,
  elektronika: DeviceMobileIcon,
  konzole: GameControllerIcon,
  laptopovi: LaptopIcon,
  slusalice: HeadphonesIcon,
  satovi: WatchIcon,
  kuca: ArmchairIcon,
  lampe: LampIcon,
  kuhinja: CookingPotIcon,
  'kafe-aparati': CoffeeIcon,
  'odeca-i-torbe': TShirtIcon,
  patike: SneakerIcon,
  ranci: BackpackIcon,
  koferi: SuitcaseIcon,
  'igre-i-knjige': DiceFiveIcon,
  knjige: BookIcon,
  stripovi: BookIcon,
  kolekcije: VinylRecordIcon,
};

export function CategoryIcon({
  slug,
  size = 20,
  className = 'text-ti',
}: {
  slug: string;
  size?: number;
  className?: string;
}) {
  const path = pathTo(useCategories(), slug);
  const icon = path.map((category) => icons[category.slug]).findLast(Boolean) ?? TagIcon;
  return createElement(icon, { size, className: `shrink-0 ${className}`, 'aria-hidden': true });
}
