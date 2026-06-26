'use client';

import { create } from 'zustand';
import type { ConfirmationResult, RecaptchaVerifier as RecaptchaVerifierType } from 'firebase/auth';
import type { User, AuthState } from '@/types';
import { authApi, USE_MOCK } from './api';

// Stored outside Zustand — these are non-serializable Firebase objects
let confirmationResult: ConfirmationResult | null = null;
let recaptchaVerifier: RecaptchaVerifierType | null = null;

// Local marker for when the HttpOnly session cookie is expected to expire. The
// cookie itself is not readable from JS, so we track its lifetime to avoid
// presenting a "logged in" UI after the cookie has already lapsed server-side.
const SESSION_EXPIRY_KEY = 'sb_session_expiry';

export interface OtpResult {
  ok: boolean;
  errorCode?: string;
}

interface AuthStore extends AuthState {
  // True once hydrate() has run on the client. Guards against redirecting
  // before localStorage has been read on a full page load.
  isHydrated: boolean;
  login: (otp: string) => Promise<OtpResult>;
  sendOtp: (phone: string) => Promise<OtpResult>;
  logout: () => void;
  setUser: (user: User) => void;
  hydrate: () => void;
}

/**
 * Zustand store holding auth state plus the OTP login, logout, and hydration actions.
 */
export const useAuthStore = create<AuthStore>((set) => ({
  user: null,
  isAuthenticated: false,
  isLoading: false,
  isHydrated: false,

  /** Restores auth state from localStorage, clearing it if the session has lapsed. */
  hydrate: () => {
    if (typeof window === 'undefined') return;
    const userJson = localStorage.getItem('sb_user');
    if (!userJson) {
      set({ user: null, isAuthenticated: false, isHydrated: true });
      return;
    }

    // The session cookie is HttpOnly (unreadable here); if its tracked lifetime has
    // elapsed, treat the session as gone rather than show a stale authenticated UI.
    const expiry = Number(localStorage.getItem(SESSION_EXPIRY_KEY) ?? 0);
    if (!expiry || Date.now() >= expiry) {
      localStorage.removeItem('sb_user');
      localStorage.removeItem(SESSION_EXPIRY_KEY);
      set({ user: null, isAuthenticated: false, isHydrated: true });
      return;
    }

    try {
      const user = JSON.parse(userJson) as User;
      set({ user, isAuthenticated: true, isHydrated: true });
    } catch {
      localStorage.removeItem('sb_user');
      localStorage.removeItem(SESSION_EXPIRY_KEY);
      set({ user: null, isAuthenticated: false, isHydrated: true });
    }
  },

  /** Sends an OTP to the given phone number via Firebase (no-op in mock mode). */
  sendOtp: async (phone: string) => {
    set({ isLoading: true });

    // Mock mode (no backend configured): skip the real Firebase SDK so the app
    // runs fully offline without Firebase credentials. login() accepts any OTP.
    if (USE_MOCK) {
      confirmationResult = null;
      set({ isLoading: false });
      return { ok: true };
    }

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

  /** Verifies the OTP, exchanges it for a session, and stores the authenticated user. */
  login: async (otp: string) => {
    set({ isLoading: true });
    try {
      let idToken: string;
      if (USE_MOCK) {
        // No real Firebase session in mock mode; the API layer returns a mock user.
        idToken = 'mock-firebase-id-token';
      } else {
        if (!confirmationResult) {
          set({ isLoading: false });
          return { ok: false, errorCode: 'auth/session-expired' };
        }
        const credential = await confirmationResult.confirm(otp);
        idToken = await credential.user.getIdToken();
      }
      const res = await authApi.verifyFirebaseToken(idToken);
      if (res.success) {
        const user = res.data.user;
        localStorage.setItem('sb_user', JSON.stringify(user));
        localStorage.setItem(SESSION_EXPIRY_KEY, String(Date.now() + res.data.expiresIn * 1000));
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

  /** Clears local auth state and notifies the backend to end the session. */
  logout: () => {
    confirmationResult = null;
    recaptchaVerifier?.clear();
    recaptchaVerifier = null;
    if (typeof window !== 'undefined') {
      localStorage.removeItem('sb_user');
      localStorage.removeItem(SESSION_EXPIRY_KEY);
    }
    authApi.logout().catch(() => {});
    set({ user: null, isAuthenticated: false });
  },

  /** Replaces the current user and persists it to localStorage. */
  setUser: (user: User) => {
    set({ user });
    if (typeof window !== 'undefined') {
      localStorage.setItem('sb_user', JSON.stringify(user));
    }
  },
}));
