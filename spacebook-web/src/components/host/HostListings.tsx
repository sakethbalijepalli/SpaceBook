'use client';

import Link from 'next/link';
import { useMySpaces } from '@/hooks/useSpaces';
import { formatINR, getCategoryEmoji } from '@/lib/utils';
import { CATEGORY_LABELS, CITY_LABELS } from '@/types';
import { Building2 } from 'lucide-react';

export default function HostListings() {
  const { data, isLoading } = useMySpaces();
  const spaces = data?.items ?? [];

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
            <Link
              key={space.id}
              href={`/spaces/${space.id}`}
              className="flex items-center gap-4 p-5 hover:bg-gray-50 transition-colors"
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
          ))}
        </div>
      )}
    </div>
  );
}
