/* ============================================================
   SpaceBook India — useFavorites hooks
   TanStack Query wrappers for the favorites (wishlist) API.
   useToggleFavorite is optimistic so the heart icon flips
   instantly without waiting for the network round-trip.
   ============================================================ */

'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { favoritesApi } from '@/lib/api';
import { queryKeys } from '@/lib/query-keys';

// ─── Queries ─────────────────────────────────────────────────

/**
 * Current user's favorited spaces.
 */
export function useFavorites(page = 0) {
  return useQuery({
    queryKey: queryKeys.favorites.list(page),
    queryFn: async () => {
      const res = await favoritesApi.getAll();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load favorites');
      return res.data;
    },
  });
}

/**
 * Set of favorited space IDs — powers the heart toggle state on
 * SpaceCard and the space detail page.
 */
export function useFavoriteIds() {
  return useQuery({
    queryKey: queryKeys.favorites.ids(),
    queryFn: async () => {
      const res = await favoritesApi.getIds();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load favorites');
      return new Set(res.data);
    },
  });
}

// ─── Mutations ───────────────────────────────────────────────

/**
 * Toggles a space's favorited state.
 *
 * @returns A mutation that adds or removes a space from favorites.
 */
export function useToggleFavorite() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async ({ spaceId, isFavorited }: { spaceId: string; isFavorited: boolean }) => {
      const res = isFavorited ? await favoritesApi.remove(spaceId) : await favoritesApi.add(spaceId);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not update favorite');
      return res;
    },

    onMutate: async ({ spaceId, isFavorited }) => {
      await queryClient.cancelQueries({ queryKey: queryKeys.favorites.ids() });

      const previous = queryClient.getQueryData<Set<string>>(queryKeys.favorites.ids());

      queryClient.setQueryData<Set<string>>(queryKeys.favorites.ids(), (old) => {
        const next = new Set(old ?? []);
        if (isFavorited) next.delete(spaceId);
        else next.add(spaceId);
        return next;
      });

      return { previous };
    },

    onError: (_err, _vars, context) => {
      if (context?.previous) {
        queryClient.setQueryData(queryKeys.favorites.ids(), context.previous);
      }
    },

    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.favorites.all });
    },
  });
}
