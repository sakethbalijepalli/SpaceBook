/* ============================================================
   SpaceBook India — useBookings hooks
   TanStack Query wrappers for all booking-related API calls.
   Includes optimistic mutations for cancel + confirm so the UI
   responds instantly without waiting for the network round-trip.
   ============================================================ */

'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { bookingsApi } from '@/lib/api';
import { queryKeys } from '@/lib/query-keys';
import type { Booking, PaginatedResponse } from '@/types';

// ─── Queries ─────────────────────────────────────────────────

/**
 * Guest's own bookings list.
 */
export function useMyBookings() {
  return useQuery({
    queryKey: queryKeys.bookings.my(),
    queryFn: async () => {
      const res = await bookingsApi.getMyBookings();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load bookings');
      return res.data; // PaginatedResponse<Booking>
    },
  });
}

/**
 * Host's incoming bookings.
 */
export function useHostBookings() {
  return useQuery({
    queryKey: queryKeys.bookings.hostAll(),
    queryFn: async () => {
      const res = await bookingsApi.getHostBookings();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load bookings');
      return res.data;
    },
  });
}

/**
 * Single booking by id.
 */
export function useBooking(id: string) {
  return useQuery({
    queryKey: queryKeys.bookings.byId(id),
    queryFn: async () => {
      const res = await bookingsApi.getById(id);
      if (!res.success) throw new Error(res.error?.message ?? 'Booking not found');
      return res.data;
    },
    enabled: Boolean(id),
  });
}

// ─── Mutations ───────────────────────────────────────────────

/**
 * Cancel a booking with an optimistic update.
 *
 * On call:
 *   1. Snapshot the current guest bookings list.
 *   2. Immediately patch the item's status to 'cancelled_guest' in the cache.
 *   3. On error, roll back to the snapshot.
 *   4. On success or error, invalidate so the server state is re-fetched.
 */
export function useCancelBooking() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      bookingsApi.cancel(id, reason),

    onMutate: async ({ id }) => {
      // Cancel any outgoing refetches so they don't clobber our optimistic update
      await queryClient.cancelQueries({ queryKey: queryKeys.bookings.my() });

      // Snapshot the previous value
      const previous = queryClient.getQueryData<PaginatedResponse<Booking>>(
        queryKeys.bookings.my()
      );

      // Optimistically update the cache
      if (previous) {
        queryClient.setQueryData<PaginatedResponse<Booking>>(
          queryKeys.bookings.my(),
          {
            ...previous,
            items: previous.items.map((b) =>
              b.id === id ? { ...b, status: 'cancelled_guest' as const } : b
            ),
          }
        );
      }

      return { previous };
    },

    onError: (_err, _vars, context) => {
      // Roll back on failure
      if (context?.previous) {
        queryClient.setQueryData(queryKeys.bookings.my(), context.previous);
      }
    },

    onSettled: (_data, _err, { id }) => {
      // Always refetch to get the authoritative server state
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.my() });
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.byId(id) });
    },
  });
}

/**
 * Host declines a booking. Optimistic update sets status to 'cancelled_host'.
 * Mirrors useCancelBooking but targets the host bookings cache.
 */
export function useDeclineBooking() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      bookingsApi.cancel(id, reason),

    onMutate: async ({ id }) => {
      await queryClient.cancelQueries({ queryKey: queryKeys.bookings.hostAll() });

      const previous = queryClient.getQueryData<PaginatedResponse<Booking>>(
        queryKeys.bookings.hostAll()
      );

      if (previous) {
        queryClient.setQueryData<PaginatedResponse<Booking>>(
          queryKeys.bookings.hostAll(),
          {
            ...previous,
            items: previous.items.map((b) =>
              b.id === id ? { ...b, status: 'cancelled_host' as const } : b
            ),
          }
        );
      }

      return { previous };
    },

    onError: (_err, _vars, context) => {
      if (context?.previous) {
        queryClient.setQueryData(queryKeys.bookings.hostAll(), context.previous);
      }
    },

    onSettled: (_data, _err, { id }) => {
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.hostAll() });
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.byId(id) });
    },
  });
}

/**
 * Confirm payment for a booking (called after Razorpay succeeds).
 * Invalidates both the booking detail and the bookings list.
 */
export function useConfirmBooking() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ id, razorpayPaymentId }: { id: string; razorpayPaymentId: string }) =>
      bookingsApi.confirm(id, razorpayPaymentId),

    onSuccess: (_data, { id }) => {
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.byId(id) });
      queryClient.invalidateQueries({ queryKey: queryKeys.bookings.my() });
    },
  });
}
