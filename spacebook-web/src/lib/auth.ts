'use client';

import { create } from 'zustand';
import type { ConfirmationResult } from 'firebase/auth';
import type { User, AuthState } from '@/types';
import { authApi } from './api';

// Stored outside Zustand — ConfirmationResult is not serializable
let confirmationResult: ConfirmationResult | null = null;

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
      const { RecaptchaVerifier, signInWithPhoneNumber } = await import('firebase/auth');
      const { firebaseAuth } = await import('./firebase');

      const verifier = new RecaptchaVerifier(firebaseAuth, 'recaptcha-container', { size: 'invisible' });
      confirmationResult = await signInWithPhoneNumber(firebaseAuth, phone, verifier);
      set({ isLoading: false });
      return true;
    } catch {
      set({ isLoading: false });
      return false;
    }
  },

  login: async (_phone: string, otp: string) => {
    set({ isLoading: true });
    try {
      if (!confirmationResult) throw new Error('No OTP session — call sendOtp first');
      const credential = await confirmationResult.confirm(otp);
      const idToken = await credential.user.getIdToken();
      const res = await authApi.verifyFirebaseToken(idToken);
      if (res.success) {
        const user = res.data.user;
        localStorage.setItem('sb_user', JSON.stringify(user));
        set({ user, isAuthenticated: true, isLoading: false });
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
    confirmationResult = null;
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
