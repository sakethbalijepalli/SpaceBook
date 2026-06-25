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
 * Fetches reviews for a space.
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
 * Creates a new space listing. Invalidates the host's space list on success.
 */
export function useCreateSpace() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: CreateSpaceRequest) => spacesApi.create(payload),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
    },
  });
}

/**
 * Updates an existing host listing. Invalidates the host's space list and the
 * edited space's detail entry so both reflect the change.
 */
export function useUpdateSpace(id: string) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: CreateSpaceRequest) => spacesApi.update(id, payload),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.byId(id) });
    },
  });
}

/**
 * Deactivates (soft-deletes) a host listing. Invalidates the host's space list,
 * from which the deactivated listing then drops out.
 */
export function useDeactivateSpace() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (id: string) => spacesApi.remove(id),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.mine() });
    },
  });
}

// ─── Reviews ─────────────────────────────────────────────────

/**
 * Submits a review for a completed/confirmed booking. On success, invalidates
 * the space's reviews list and detail (its average rating just changed).
 */
export function useCreateReview(spaceId: string) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: CreateReviewRequest) => reviewsApi.create(payload),

    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.reviews(spaceId) });
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.byId(spaceId) });
    },
  });
}
