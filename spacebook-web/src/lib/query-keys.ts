/* ============================================================
   SpaceBook India — Centralized Query Key Factory
   All query keys live here so that invalidateQueries calls in
   mutations always target exactly the right cache entries.

   Usage:
     queryKeys.spaces.search({ city: 'hyderabad' })
     queryKeys.bookings.my()
   ============================================================ */

import type { SpaceSearchParams } from '@/types';

export const queryKeys = {
  spaces: {
    /** Matches ALL space-related cache entries */
    all: ['spaces'] as const,

    /** Matches every search result entry regardless of params */
    searches: () => [...queryKeys.spaces.all, 'search'] as const,

    /** Unique key per filter combination */
    search: (params: SpaceSearchParams) =>
      [...queryKeys.spaces.searches(), params] as const,

    /** Matches every detail entry */
    details: () => [...queryKeys.spaces.all, 'detail'] as const,

    /** Unique key per space id */
    byId: (id: string) => [...queryKeys.spaces.details(), id] as const,

    /** Availability slots for a space on a specific date */
    availability: (id: string, date: string) =>
      [...queryKeys.spaces.byId(id), 'availability', date] as const,

    /** Reviews for a specific space */
    reviews: (id: string) =>
      [...queryKeys.spaces.byId(id), 'reviews'] as const,

    /** Host's own space listings */
    mine: () => [...queryKeys.spaces.all, 'mine'] as const,
  },

  bookings: {
    /** Matches ALL booking-related cache entries */
    all: ['bookings'] as const,

    /** Guest's own bookings list */
    my: () => [...queryKeys.bookings.all, 'my'] as const,

    /** Host's incoming bookings list */
    hostAll: () => [...queryKeys.bookings.all, 'host'] as const,

    /** Single booking by id */
    byId: (id: string) => [...queryKeys.bookings.all, 'detail', id] as const,
  },
  favorites: {
    /** Matches ALL favorite-related cache entries */
    all: ['favorites'] as const,

    /** Paginated list of the current user's favorited spaces */
    list: (page: number) => [...queryKeys.favorites.all, 'list', page] as const,

    /** Set of favorited space IDs, for toggle-state lookups */
    ids: () => [...queryKeys.favorites.all, 'ids'] as const,
  },
  users: {
    me: () => ['users', 'me'] as const,
  },
  admin: {
    /** Matches ALL admin-related cache entries */
    all: ['admin'] as const,

    /** Listings awaiting approval */
    pendingSpaces: () => [...queryKeys.admin.all, 'pending-spaces'] as const,

    /** Admin audit log */
    auditLog: () => [...queryKeys.admin.all, 'audit-log'] as const,
  },
} as const;
