import { getMeQueryKey, type Problem } from '@swapverse/api';
import { MutationCache, QueryCache, QueryClient } from '@tanstack/react-query';

/** Loads again whatever these operations of the API have shown so far. */
export const refresh = (...operations: string[]) =>
  queryClient.invalidateQueries({
    predicate: ({ queryKey }) =>
      operations.includes((queryKey[0] as { _id?: string } | undefined)?._id ?? ''),
  });

export const statusOf = (error: unknown) => (error as Partial<Problem> | null)?.status;

/** The session ended in the meantime: pages for signed-in people then lead to the sign-in page. */
function forgetAccount(error: unknown) {
  if ((error as Partial<Problem> | null)?.code === 'NOT_SIGNED_IN') {
    queryClient.setQueryData(getMeQueryKey(), null);
  }
}

export const queryClient: QueryClient = new QueryClient({
  queryCache: new QueryCache({ onError: forgetAccount }),
  mutationCache: new MutationCache({ onError: forgetAccount }),
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      // What the server refused once it will refuse again; only a broken connection is worth another try.
      retry: (failures, error) => failures < 2 && (statusOf(error) ?? 500) >= 500,
    },
  },
});
