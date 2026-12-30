import { previewMatches, type PreferencesPreview } from '@swapverse/api';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';

const TYPING_MS = 300;

/** How many listings would fit with what is being chosen. Asks again when a person stops changing it. */
export function useMatchPreview(id: number | undefined, wanted: PreferencesPreview, size = 0) {
  const now = JSON.stringify(wanted);
  const [body, setBody] = useState(now);
  useEffect(() => {
    const timer = setTimeout(() => setBody(now), TYPING_MS);
    return () => clearTimeout(timer);
  }, [now]);
  return useQuery({
    queryKey: [{ _id: 'previewMatches' }, id, size, body],
    queryFn: async ({ signal }) => {
      const { data } = await previewMatches({
        path: { id: id ?? 0 },
        query: { size },
        body: JSON.parse(body) as PreferencesPreview,
        signal,
        throwOnError: true,
      });
      return data;
    },
    enabled: id !== undefined && wanted.categories.length > 0,
    placeholderData: keepPreviousData,
  });
}
