'use client';

import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { queryKeys } from '@/lib/query-keys';
import { usersApi } from '@/lib/api';
import { useAuthStore } from '@/lib/auth';
import type { UpdateProfileRequest } from '@/types';

export function useProfile() {
  const { data, isLoading, isError } = useQuery({
    queryKey: queryKeys.users.me(),
    queryFn: async () => {
      const res = await usersApi.getMe();
      if (!res.success) throw new Error(res.error?.message ?? 'Failed to load profile');
      return res.data;
    },
  });
  return { profile: data, isLoading, isError };
}

export function useUpdateProfile() {
  const qc = useQueryClient();
  const setUser = useAuthStore(s => s.setUser);
  return useMutation({
    mutationFn: (payload: UpdateProfileRequest) => usersApi.updateMe(payload),
    onSuccess: (res) => {
      if (res.success) {
        setUser(res.data);
        qc.invalidateQueries({ queryKey: queryKeys.users.me() });
      }
    },
  });
}
