import { myWishesOptions } from '@swapverse/api';
import { useQuery } from '@tanstack/react-query';
import { useAccount } from '../../app/useAccount';

/** Listings this person already wants. */
export function useWishedIds(): Set<number> {
  const { account } = useAccount();
  const { data } = useQuery({ ...myWishesOptions(), enabled: account !== null });
  return new Set(data?.map(({ wanted }) => wanted.id));
}
