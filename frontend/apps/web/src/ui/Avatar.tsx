const tints = [
  'bg-[#dbe3f1] text-[#24365e]',
  'bg-[#ddebe3] text-[#1e4d3b]',
  'bg-[#f2e6d5] text-[#6a4318]',
  'bg-[#f0dee2] text-[#6e2739]',
  'bg-[#e5e0f2] text-[#41327a]',
  'bg-[#d8e9ed] text-[#184b5b]',
];

type AvatarProps = {
  person: { id: number; firstName: string; lastName: string };
  /** The signed-in person is always blue. */
  you?: boolean;
  className?: string;
};

/** Initials in a colour that is always the same for one person. */
export function Avatar({ person, you = false, className = 'size-10 text-small' }: AvatarProps) {
  return (
    <span
      aria-hidden
      className={`inline-flex shrink-0 items-center justify-center rounded-full font-semibold select-none ${you ? 'bg-ti text-white' : tints[person.id % tints.length]} ${className}`}
    >
      {person.firstName.charAt(0)}
      {person.lastName.charAt(0)}
    </span>
  );
}
