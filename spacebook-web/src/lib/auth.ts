/* ============================================================
   SpaceBook India — Auth Store (Zustand)
   Manages auth state, OTP flow, and JWT token lifecycle.

   SECURITY TODO(§7.1): Tokens are currently stored in localStorage.
   The spec mandates HttpOnly, Secure, SameSite=Strict cookies.
   Migration requires backend changes:
     1. Server sets the access/refresh tokens as HttpOnly cookies
     2. fetchApi reads the cookie automatically (no manual header)
     3. Remove all localStorage.setItem/getItem for tokens
   This is tracked as a pre-launch blocker. Do NOT ship to
   production with localStorage token storage — it is vulnerable
   to XSS exfiltration.
   ============================================================ */

'use client';

import { create } from 'zustand';
import type { User, AuthState } from '@/types';
import { authApi } from './api';
import { MOCK_USERS } from './mock-data';

interface AuthStore extends AuthState {
  login: (phone: string, otp: string) => Promise<boolean>;
  sendOtp: (phone: string) => Promise<boolean>;
  logout: () => void;
  setUser: (user: User) => void;
  hydrate: () => void;
}

export const useAuthStore = create<AuthStore>((set) => ({
  user: null,
  accessToken: null,
  isAuthenticated: false,
  isLoading: false,

  hydrate: () => {
    if (typeof window === 'undefined') return;
    const token = localStorage.getItem('sb_access_token');
    const userJson = localStorage.getItem('sb_user');
    if (token && userJson) {
      try {
        const user = JSON.parse(userJson) as User;
        set({ user, accessToken: token, isAuthenticated: true });
      } catch {
        localStorage.removeItem('sb_access_token');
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
        // In mock mode, use a mock user
        const user = MOCK_USERS[0];
        localStorage.setItem('sb_access_token', res.data.accessToken);
        localStorage.setItem('sb_user', JSON.stringify(user));
        set({
          user,
          accessToken: res.data.accessToken,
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
      localStorage.removeItem('sb_access_token');
      localStorage.removeItem('sb_user');
    }
    authApi.logout().catch(() => {});
    set({ user: null, accessToken: null, isAuthenticated: false });
  },

  setUser: (user: User) => {
    set({ user });
    if (typeof window !== 'undefined') {
      localStorage.setItem('sb_user', JSON.stringify(user));
    }
  },
}));
