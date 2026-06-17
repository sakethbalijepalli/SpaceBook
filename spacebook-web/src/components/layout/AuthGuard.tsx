'use client';

/* ============================================================
   SpaceBook India — AuthGuard
   Client-side route protection component.

   Wrap any page that requires authentication:
     <AuthGuard>           → requires login
     <AuthGuard role="host"> → requires login + host role

   Redirects to /login if the user is not authenticated or
   does not have the required role.

   NOTE: This is a UX convenience, not a security boundary.
   Real authorization MUST be enforced server-side at every
   API endpoint (§7.1). Never rely on client-side guards alone.
   ============================================================ */

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuthStore } from '@/lib/auth';
import type { UserRole } from '@/types';

interface AuthGuardProps {
  children: React.ReactNode;
  /** If set, the user must also have this role. */
  role?: UserRole;
}

export default function AuthGuard({ children, role }: AuthGuardProps) {
  const router = useRouter();
  const { isAuthenticated, user, hydrate } = useAuthStore();

  // Hydrate auth state from storage on mount.
  useEffect(() => {
    hydrate();
  }, [hydrate]);

  useEffect(() => {
    // Wait for hydration before checking auth state.
    if (typeof window === 'undefined') return;

    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }

    if (role && user?.role !== role) {
      router.replace('/login');
    }
  }, [isAuthenticated, user, role, router]);

  // While redirecting, render nothing (prevents flash of protected content).
  if (!isAuthenticated) {
    return null;
  }

  if (role && user?.role !== role) {
    return null;
  }

  return <>{children}</>;
}
