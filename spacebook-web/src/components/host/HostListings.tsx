'use client';

import { useState } from 'react';
import Link from 'next/link';
import { useMySpaces, useDeactivateSpace } from '@/hooks/useSpaces';
import { formatINR, getCategoryEmoji } from '@/lib/utils';
import { CATEGORY_LABELS, CITY_LABELS } from '@/types';
import { Building2 } from 'lucide-react';

/**
 * Renders the current host's listings with loading, empty, and management states.
 */
export default function HostListings() {
  const { data, isLoading } = useMySpaces();
  const spaces = data?.items ?? [];
  const deactivate = useDeactivateSpace();
  const [confirmingId, setConfirmingId] = useState<string | null>(null);

  const handleDeactivate = (id: string) => {
    deactivate.mutate(id, { onSettled: () => setConfirmingId(null) });
  };

  return (
    <div className="bg-white border border-gray-200 rounded-sm">
      <div className="flex items-center justify-between p-5 border-b border-gray-100">
        <h2 className="font-display font-semibold text-gray-900">My Listings</h2>
        {!isLoading && (
          <span className="text-xs text-gray-400">
            <span className="font-mono">{spaces.length}</span> active
          </span>
        )}
      </div>

      {isLoading ? (
        <div className="p-5 space-y-4">
          {Array.from({ length: 2 }).map((_, i) => (
            <div key={i} className="flex items-center gap-4">
              <div className="w-10 h-10 skeleton rounded-sm" />
              <div className="flex-1 space-y-2">
                <div className="h-4 w-48 skeleton rounded-sm" />
                <div className="h-3 w-32 skeleton rounded-sm" />
              </div>
              <div className="h-5 w-24 skeleton rounded-sm" />
            </div>
          ))}
        </div>
      ) : spaces.length === 0 ? (
        <div className="text-center py-12">
          <Building2 className="w-10 h-10 text-gray-300 mx-auto mb-3" />
          <p className="text-sm text-gray-500">No listings yet</p>
          <Link
            href="/host/spaces/new"
            className="text-xs text-violet-600 hover:text-violet-700 mt-2 inline-block"
          >
            Create your first listing →
          </Link>
        </div>
      ) : (
        <div className="divide-y divide-gray-100">
          {spaces.map((space) => (
            <div
              key={space.id}
              className="flex items-center gap-4 p-5 hover:bg-gray-50 transition-colors"
            >
              <Link
                href={`/spaces/${space.id}`}
                className="flex items-center gap-4 flex-1 min-w-0 focus:outline-none focus:ring-2 focus:ring-violet-500 rounded-sm"
              >
                <div className="w-10 h-10 bg-amber-50 rounded-sm flex items-center justify-center flex-shrink-0">
                  <span className="text-lg">{getCategoryEmoji(space.category)}</span>
                </div>

                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium text-gray-900 truncate">{space.title}</p>
                  <p className="text-xs text-gray-500">
                    {CATEGORY_LABELS[space.category]} · {CITY_LABELS[space.city]}
                  </p>
                </div>

                <div className="text-right flex-shrink-0">
                  <p className="font-mono text-sm font-medium text-gray-900">
                    {formatINR(space.pricePerHour)}/hr
                  </p>
                  <span
                    className={`text-[10px] font-bold uppercase tracking-widest font-mono mt-1 inline-block ${
                      space.isActive ? 'text-green-600' : 'text-gray-400'
                    }`}
                  >
                    {space.isActive ? 'ACTIVE' : 'INACTIVE'}
                  </span>
                </div>
              </Link>

              <div className="flex items-center gap-3 flex-shrink-0">
                {confirmingId === space.id ? (
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => handleDeactivate(space.id)}
                      disabled={deactivate.isPending}
                      className="text-xs font-medium text-red-600 hover:text-red-700 focus:outline-none focus:ring-2 focus:ring-violet-500"
                    >
                      Confirm
                    </button>
                    <span className="text-gray-300">·</span>
                    <button
                      onClick={() => setConfirmingId(null)}
                      className="text-xs font-medium text-gray-500 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-violet-500"
                    >
                      Cancel
                    </button>
                  </div>
                ) : (
                  <>
                    <Link
                      href={`/host/spaces/${space.id}/edit`}
                      className="text-xs font-medium text-violet-600 hover:text-violet-700 focus:outline-none focus:ring-2 focus:ring-violet-500 rounded-sm"
                    >
                      Edit
                    </Link>
                    <button
                      onClick={() => setConfirmingId(space.id)}
                      className="text-xs font-medium text-gray-500 hover:text-red-600 focus:outline-none focus:ring-2 focus:ring-violet-500"
                    >
                      Deactivate
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
