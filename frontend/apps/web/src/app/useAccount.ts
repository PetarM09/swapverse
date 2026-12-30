import { getMe, getMeQueryKey, type Profile } from '@swapverse/api';
import { queryOptions, useQuery } from '@tanstack/react-query';
import { queryClient } from './queryClient';

/** The signed-in person, or null for a guest. */
export const accountQuery = queryOptions({
  queryKey: getMeQueryKey(),
  queryFn: async ({ signal }): Promise<Profile | null> => {
    const { data, error, response } = await getMe({ signal });
    if (data) return data;
    if (response?.status === 401) return null;
    throw error;
  },
  staleTime: 5 * 60_000,
});

/** After signing in or up. Distances depend on the person, so what a guest has seen is not kept. */
export async function startSession() {
  queryClient.clear();
  await queryClient.fetchQuery(accountQuery);
}

export function useAccount() {
  const { data, isPending } = useQuery(accountQuery);
  return { account: data ?? null, isPending };
}
