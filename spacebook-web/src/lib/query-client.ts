/* ============================================================
   SpaceBook India — TanStack Query client singleton
   Import this wherever a QueryClient instance is needed
   (layout, SSR prefetch, tests).
   ============================================================ */

import { QueryClient } from '@tanstack/react-query';

function makeQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        // Data is considered fresh for 60 seconds — avoids refetch on every
        // re-render / navigation while still staying reasonably up-to-date.
        staleTime: 60_000,
        // Keep unused cache entries for 5 minutes before garbage-collecting.
        gcTime: 5 * 60_000,
        // Retry once on failure before surfacing the error to the UI.
        retry: 1,
        // Refetch when the browser tab regains focus (user switches back).
        refetchOnWindowFocus: true,
      },
      mutations: {
        // Surface mutation errors in the console during development.
        onError: (error) => {
          if (process.env.NODE_ENV !== 'production') {
            console.error('[SpaceBook mutation error]', error);
          }
        },
      },
    },
  });
}

// In Next.js App Router each server-side render creates its own QueryClient.
// On the browser we reuse a module-level singleton so the cache persists
// across route navigations without a page reload.
let browserQueryClient: QueryClient | undefined;

export function getQueryClient(): QueryClient {
  if (typeof window === 'undefined') {
    // Server — always create a new client so per-request caches don't bleed.
    return makeQueryClient();
  }
  if (!browserQueryClient) {
    browserQueryClient = makeQueryClient();
  }
  return browserQueryClient;
}
