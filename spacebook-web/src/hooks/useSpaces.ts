/* ============================================================
   SpaceBook India — useSpaces hooks
   TanStack Query wrappers for all space-related API calls.
   ============================================================ */

'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { spacesApi, reviewsApi } from '@/lib/api';
import { queryKeys } from '@/lib/query-keys';
import type { SpaceSearchParams, CreateSpaceRequest, CreateReviewRequest } from '@/types';

// ─── Space Search ────────────────────────────────────────────

/**
 * Fetches a paginated, filtered list of spaces.
 * Cached per unique combination of filter params.
 * The `keepPreviousData` behaviour (built-in in v5) prevents the grid
 * from flashing empty while filter changes are loading.
 */
export function useSpacesSearch(params: SpaceSearchParams) {
  return useQuery({
    queryKey: queryKeys.spaces.search(params),
    queryFn: async () => {
      const res = await spacesApi.search(params);
      if (!res.success) throw new Error(res.error?.message ?? 'Search failed');
      return res.data; // PaginatedResponse<Space>
    },
    placeholderData: (prev) => prev, // keep previous data while new filters load
  });
}

// ─── Space Detail ────────────────────────────────────────────

/**
 * Fetches a single space by id.
 * Disabled when id is empty / undefined.
 */
export function useSpaceDetail(id: string) {
  return useQuery({
    queryKey: queryKeys.spaces.byId(id),
    queryFn: async () => {
      const res = await spacesApi.getById(id);
      if (!res.success) throw new Error(res.error?.message ?? 'Space not found');
      return res.data; // Space
    },
    enabled: Boolean(id),
  });
}

// ─── Availability ────────────────────────────────────────────

/**
 * Fetches available time slots for a space on a given date.
 * Short staleTime (30s) so slots stay fresh during booking flow.
 */
export function useSpaceAvailability(id: string, date: string) {
  return useQuery({
    queryKey: queryKeys.spaces.availability(id, date),
    queryFn: async () => {
      const res = await spacesApi.getAvailability(id, date);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load availability');
      return res.data; // TimeSlot[]
    },
    enabled: Boolean(id) && Boolean(date),
    staleTime: 30_000, // slots can change quickly — refresh every 30s
  });
}

// ─── Reviews ─────────────────────────────────────────────────

/**
 * Fetches the reviews for a space.
 *
 * @param id - The space identifier
 * @returns The paginated reviews for the space
 */
export function useSpaceReviews(id: string) {
  return useQuery({
    queryKey: queryKeys.spaces.reviews(id),
    queryFn: async () => {
      const res = await spacesApi.getReviews(id);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load reviews');
      return res.data; // PaginatedResponse<Review>
    },
    enabled: Boolean(id),
  });
}

// ─── Host: My Spaces ─────────────────────────────────────────

/**
 * Fetches the authenticated host's own active listings.
 */
export function useMySpaces() {
  return useQuery({
    queryKey: queryKeys.spaces.mine(),
    queryFn: async () => {
      const res = await spacesApi.getMySpaces();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load your listings');
      return res.data; // PaginatedResponse<Space>
    },
  });
}

/**
 * Creates a space listing.
 *
 * Invalidates the authenticated host's space list after a successful mutation.
 */
export function useCreateSpace() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (payload: CreateSpaceRequest) => {
      const res = await spacesApi.create(payload);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not create listing');
      return res;
    },

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
    },
  });
}

/**
 * Updates a host listing.
 *
 * @param id - The listing ID to update
 */
export function useUpdateSpace(id: string) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (payload: CreateSpaceRequest) => {
      const res = await spacesApi.update(id, payload);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not update listing');
      return res;
    },

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.byId(id) });
    },
  });
}

/**
 * Deactivates a host listing.
 *
 * @returns The mutation used to deactivate a space listing.
 */
export function useDeactivateSpace() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (id: string) => {
      const res = await spacesApi.remove(id);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not deactivate listing');
      return res;
    },

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
    },
  });
}

// ─── Reviews ─────────────────────────────────────────────────

/**
 * Creates a review for a space.
 *
 * @param spaceId - The space whose review data is refreshed after submission.
 * @returns A mutation for submitting a review.
 */
export function useCreateReview(spaceId: string) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async (payload: CreateReviewRequest) => {
      const res = await reviewsApi.create(payload);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not submit review');
      return res;
    },

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.reviews(spaceId) });
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.byId(spaceId) });
    },
  });
}
