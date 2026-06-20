'use client';

import { create } from 'zustand';
import type { ConfirmationResult, RecaptchaVerifier as RecaptchaVerifierType } from 'firebase/auth';
import type { User, AuthState } from '@/types';
import { authApi } from './api';

// Stored outside Zustand — these are non-serializable Firebase objects
let confirmationResult: ConfirmationResult | null = null;
let recaptchaVerifier: RecaptchaVerifierType | null = null;

export interface OtpResult {
  ok: boolean;
  errorCode?: string;
}

interface AuthStore extends AuthState {
  login: (otp: string) => Promise<OtpResult>;
  sendOtp: (phone: string) => Promise<OtpResult>;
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

      // Clear any existing verifier before mounting a new one on the same element
      recaptchaVerifier?.clear();
      recaptchaVerifier = new RecaptchaVerifier(firebaseAuth, 'recaptcha-container', { size: 'invisible' });
      confirmationResult = await signInWithPhoneNumber(firebaseAuth, phone, recaptchaVerifier);
      set({ isLoading: false });
      return { ok: true };
    } catch (e) {
      recaptchaVerifier?.clear();
      recaptchaVerifier = null;
      const errorCode = (e as { code?: string }).code ?? 'unknown';
      set({ isLoading: false });
      return { ok: false, errorCode };
    }
  },

  login: async (otp: string) => {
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
        return { ok: true };
      }
      set({ isLoading: false });
      return { ok: false, errorCode: res.error?.code ?? 'api-error' };
    } catch (e) {
      const errorCode = (e as { code?: string }).code ?? 'unknown';
      set({ isLoading: false });
      return { ok: false, errorCode };
    }
  },

  logout: () => {
    confirmationResult = null;
    recaptchaVerifier?.clear();
    recaptchaVerifier = null;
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
