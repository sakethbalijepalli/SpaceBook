'use client';

/* ============================================================
   SpaceBook India — Client Providers
   Wraps the app in TanStack QueryClientProvider.
   Kept as a separate 'use client' boundary so the root
   layout.tsx can remain a Server Component.
   ============================================================ */

import { QueryClientProvider } from '@tanstack/react-query';
import { ReactQueryDevtools } from '@tanstack/react-query-devtools';
import { getQueryClient } from '@/lib/query-client';

export default function Providers({ children }: { children: React.ReactNode }) {
  // getQueryClient() returns the browser singleton (or a new instance on the server).
  // We call it here (not at module level) to avoid creating it during SSR of layout.
  const queryClient = getQueryClient();

  return (
    <QueryClientProvider client={queryClient}>
      {children}
      {/* DevTools only rendered in development; tree-shaken in production build */}
      <ReactQueryDevtools initialIsOpen={false} buttonPosition="bottom-right" />
    </QueryClientProvider>
  );
}
