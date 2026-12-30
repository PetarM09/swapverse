import { changeProfileMutation, getMeQueryKey } from '@swapverse/api';
import { useMutation } from '@tanstack/react-query';
import { queryClient, refresh } from '../../app/queryClient';

/** Distances on every listing are measured from the place in the profile. */
export function useChangeProfile(onSaved: () => void) {
  return useMutation({
    ...changeProfileMutation(),
    onSuccess: (profile) => {
      queryClient.setQueryData(getMeQueryKey(), profile);
      void refresh('findListings', 'getListing', 'myWishes', 'wishOptions');
      onSaved();
    },
  });
}
