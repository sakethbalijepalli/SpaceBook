'use client';

import { useState } from 'react';
import Button from '@/components/ui/Button';
import { formatINR, getCategoryEmoji } from '@/lib/utils';
import type { Space } from '@/types';

interface PendingSpaceRowProps {
  space: Space;
  onApprove: (id: string) => void;
  isApproving: boolean;
}

/**
 * Renders a single pending listing with an inline-confirm Approve control.
 *
 * @param space - The pending listing to display
 * @param onApprove - Invoked with the space id when approval is confirmed
 * @param isApproving - Whether an approval request is currently in flight
 */
export default function PendingSpaceRow({ space, onApprove, isApproving }: PendingSpaceRowProps) {
  const [confirming, setConfirming] = useState(false);

  return (
    <div className="flex items-center justify-between gap-4 border border-gray-200 rounded-sm p-4">
      <div className="min-w-0">
        <div className="flex items-center gap-2">
          <span aria-hidden>{getCategoryEmoji(space.category)}</span>
          <h3 className="font-display font-bold text-gray-900 truncate">{space.title}</h3>
        </div>
        <p className="text-sm text-gray-500 truncate">{space.address}</p>
        <p className="text-xs text-gray-400 mt-1">
          Host: {space.host?.fullName ?? 'Unknown'} ·{' '}
          <span className="font-mono">{formatINR(space.pricePerHour)}/hr</span>
        </p>
      </div>

      {confirming ? (
        <div className="flex items-center gap-2 shrink-0">
          <Button
            variant="primary"
            size="sm"
            onClick={() => onApprove(space.id)}
            disabled={isApproving}
          >
            {isApproving ? 'Approving…' : 'Confirm'}
          </Button>
          <Button variant="ghost" size="sm" onClick={() => setConfirming(false)} disabled={isApproving}>
            Cancel
          </Button>
        </div>
      ) : (
        <Button variant="outline" size="sm" className="shrink-0" onClick={() => setConfirming(true)}>
          Approve
        </Button>
      )}
    </div>
  );
}
