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

/**
 * Protects a route by requiring authentication and, optionally, a matching user role.
 *
 * @param children - Content to render when access is granted
 * @param role - Required user role for access
 */
export default function AuthGuard({ children, role }: AuthGuardProps) {
  const router = useRouter();
  // `isHydrated` is owned by the Zustand store and flipped true inside hydrate(),
  // so we never call a React setState synchronously from an effect here. On
  // client-side navigation the store is already hydrated, so there is no flash.
  const { isAuthenticated, user, hydrate, isHydrated } = useAuthStore();

  useEffect(() => {
    hydrate();
  }, [hydrate]);

  useEffect(() => {
    if (!isHydrated) return; // wait until hydration completes before redirecting

    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }

    if (role && user?.role !== role) {
      router.replace('/login');
    }
  }, [isAuthenticated, user, role, router, isHydrated]);

  // Render nothing while hydrating or when access is denied.
  if (!isHydrated || !isAuthenticated) return null;
  if (role && user?.role !== role) return null;

  return <>{children}</>;
}
