/* ============================================================
   SpaceBook India — useAdmin hooks
   TanStack Query wrappers for admin moderation API calls.
   ============================================================ */

'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { adminApi } from '@/lib/api';
import { queryKeys } from '@/lib/query-keys';

// ─── Pending Listings ────────────────────────────────────────

/**
 * Fetches active listings awaiting admin approval.
 *
 * @returns The paginated pending listings.
 */
export function usePendingSpaces() {
  return useQuery({
    queryKey: queryKeys.admin.pendingSpaces(),
    queryFn: async () => {
      const res = await adminApi.getPendingSpaces();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load pending listings');
      return res.data; // PaginatedResponse<Space>
    },
  });
}

// ─── Approve Listing ─────────────────────────────────────────

/**
 * Approves a pending listing and refreshes the pending queue and audit log.
 *
 * @returns The approve mutation.
 */
export function useApproveSpace() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (id: string) => {
      const res = await adminApi.approveSpace(id);
      if (!res.success) throw new Error(res.error?.message ?? 'Could not approve listing');
      return res.data; // Space
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.admin.pendingSpaces() });
      queryClient.invalidateQueries({ queryKey: queryKeys.admin.auditLog() });
      // Newly approved listings now appear in public search results.
      queryClient.invalidateQueries({ queryKey: queryKeys.spaces.searches() });
    },
  });
}

// ─── Audit Log ───────────────────────────────────────────────

/**
 * Fetches the admin audit log, most recent first.
 *
 * @returns The paginated audit log entries.
 */
export function useAuditLog() {
  return useQuery({
    queryKey: queryKeys.admin.auditLog(),
    queryFn: async () => {
      const res = await adminApi.getAuditLog();
      if (!res.success) throw new Error(res.error?.message ?? 'Could not load audit log');
      return res.data; // PaginatedResponse<AuditLogEntry>
    },
  });
}
