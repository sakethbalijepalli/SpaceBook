'use client';

import { useState } from 'react';
import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import { useHostBookings, useDeclineBooking } from '@/hooks/useBookings';
import { formatINR, formatDate, getCategoryEmoji } from '@/lib/utils';
import { BarChart3 } from 'lucide-react';
import type { BookingStatus } from '@/types';

/**
 * Determines whether a booking can be declined.
 *
 * @param status - The booking status to check
 * @returns `true` if `status` is `pending` or `confirmed`, `false` otherwise.
 */
function canDecline(status: BookingStatus) {
  return status === 'pending' || status === 'confirmed';
}

/**
 * Renders the host's recent bookings list with loading, empty, and decline actions.
 */
export default function HostBookingsList() {
  const { data, isLoading } = useHostBookings();
  const bookings = data?.items ?? [];
  const declineBooking = useDeclineBooking();
  const [confirmingDecline, setConfirmingDecline] = useState<string | null>(null);

  const handleDecline = (id: string) => {
    declineBooking.mutate({ id, reason: 'Declined by host' });
    setConfirmingDecline(null);
  };

  return (
    <div className="bg-white border border-gray-200 rounded-sm">
      <div className="flex items-center justify-between p-5 border-b border-gray-100">
        <h2 className="font-display font-semibold text-gray-900">Recent Bookings</h2>
        <span className="text-xs text-gray-400">
          Showing last <span className="font-mono">{bookings.length}</span>
        </span>
      </div>

      {isLoading ? (
        <div className="p-5 space-y-4">
          {Array.from({ length: 3 }).map((_, i) => (
            <div key={i} className="flex items-center gap-4">
              <div className="w-10 h-10 skeleton rounded-sm" />
              <div className="flex-1 space-y-2">
                <div className="h-4 w-36 skeleton rounded-sm" />
                <div className="h-3 w-48 skeleton rounded-sm" />
              </div>
              <div className="h-5 w-20 skeleton rounded-sm" />
            </div>
          ))}
        </div>
      ) : bookings.length === 0 ? (
        <div className="text-center py-12">
          <BarChart3 className="w-10 h-10 text-gray-300 mx-auto mb-3" />
          <p className="text-sm text-gray-500">No bookings yet</p>
        </div>
      ) : (
        <div className="divide-y divide-gray-100">
          {bookings.map((booking) => (
            <div
              key={booking.id}
              className="flex items-center gap-4 p-5 hover:bg-gray-50 transition-colors"
            >
              <div className="w-10 h-10 bg-violet-50 rounded-sm flex items-center justify-center flex-shrink-0">
                <span className="text-lg">
                  {booking.space ? getCategoryEmoji(booking.space.category) : '🏢'}
                </span>
              </div>

              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-gray-900 truncate">
                  {booking.guest?.fullName || 'Guest'}
                </p>
                <p className="text-xs text-gray-500">
                  {booking.space?.title ?? 'Unknown space'} · {formatDate(booking.startTime)}
                </p>
              </div>

              <div className="flex items-center gap-3 flex-shrink-0">
                <div className="text-right">
                  <p className="font-mono text-sm font-medium text-gray-900">
                    {formatINR(booking.hostPayout)}
                  </p>
                  <Badge status={booking.status} className="mt-1" />
                </div>

                {canDecline(booking.status) && (
                  confirmingDecline === booking.id ? (
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleDecline(booking.id)}
                        className="text-xs font-medium text-red-600 hover:text-red-700 focus:outline-none focus:ring-2 focus:ring-violet-500"
                      >
                        Confirm decline
                      </button>
                      <span className="text-gray-300">·</span>
                      <button
                        onClick={() => setConfirmingDecline(null)}
                        className="text-xs font-medium text-gray-500 hover:text-gray-700 focus:outline-none focus:ring-2 focus:ring-violet-500"
                      >
                        Never mind
                      </button>
                    </div>
                  ) : (
                    <Button
                      variant="ghost"
                      size="sm"
                      onClick={() => setConfirmingDecline(booking.id)}
                      disabled={declineBooking.isPending}
                    >
                      Decline
                    </Button>
                  )
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
