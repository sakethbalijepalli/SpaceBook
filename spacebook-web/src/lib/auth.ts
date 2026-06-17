'use client';

import { create } from 'zustand';
import type { User, AuthState } from '@/types';
import { authApi } from './api';

interface AuthStore extends AuthState {
  login: (phone: string, otp: string) => Promise<boolean>;
  sendOtp: (phone: string) => Promise<boolean>;
  logout: () => void;
  setUser: (user: User) => void;
  hydrate: () => void;
}

export const useAuthStore = create<AuthStore>((set) => ({
  user: null,
  isAuthenticated: false,
  isLoading: false,

  hydrate: () => {
    if (typeof window === 'undefined') return;
    const userJson = localStorage.getItem('sb_user');
    if (userJson) {
      try {
        const user = JSON.parse(userJson) as User;
        set({ user, isAuthenticated: true });
      } catch {
        localStorage.removeItem('sb_user');
      }
    }
  },

  sendOtp: async (phone: string) => {
    set({ isLoading: true });
    try {
      const res = await authApi.sendOtp(phone);
      set({ isLoading: false });
      return res.success;
    } catch {
      set({ isLoading: false });
      return false;
    }
  },

  login: async (phone: string, otp: string) => {
    set({ isLoading: true });
    try {
      const res = await authApi.verifyOtp(phone, otp);
      if (res.success) {
        const user = res.data.user;
        localStorage.setItem('sb_user', JSON.stringify(user));
        set({
          user,
          isAuthenticated: true,
          isLoading: false,
        });
        return true;
      }
      set({ isLoading: false });
      return false;
    } catch {
      set({ isLoading: false });
      return false;
    }
  },

  logout: () => {
    if (typeof window !== 'undefined') {
      localStorage.removeItem('sb_user');
    }
    authApi.logout().catch(() => {});
    set({ user: null, isAuthenticated: false });
  },

  setUser: (user: User) => {
    set({ user });
    if (typeof window !== 'undefined') {
      localStorage.setItem('sb_user', JSON.stringify(user));
    }
  },
}));
