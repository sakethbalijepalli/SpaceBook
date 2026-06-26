'use client';

import { useState } from 'react';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import { useMyBookings } from '@/hooks/useBookings';
import type { BookingStatus } from '@/types';
import { CATEGORY_LABELS } from '@/types';
import { formatINR, formatDateTime, getCategoryEmoji, cn } from '@/lib/utils';
import { Calendar, MapPin, Clock } from 'lucide-react';

const statusFilters: { value: BookingStatus | 'all'; label: string }[] = [
  { value: 'all', label: 'All' },
  { value: 'confirmed', label: 'Upcoming' },
  { value: 'completed', label: 'Completed' },
  { value: 'cancelled_guest', label: 'Cancelled' },
  { value: 'pending', label: 'Pending' },
];

/**
 * Renders the bookings page with status filters and booking details.
 */
export default function BookingsPage() {
  const [filter, setFilter] = useState<BookingStatus | 'all'>('all');

  // TanStack Query — replaces the manual useEffect load.
  const { data, isLoading } = useMyBookings();
  const bookings = data?.items ?? [];

  const filtered = filter === 'all'
    ? bookings
    : bookings.filter(b => b.status === filter);

  return (
    <AuthGuard>
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          {/* Header */}
          <div className="mb-6">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
              My Bookings
            </p>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
              Your{' '}
              <span className="text-violet-600 underline decoration-2 underline-offset-4">
                reservations
              </span>
            </h1>
          </div>

          {/* Status Filter Tabs */}
          <div className="flex flex-wrap gap-2 mb-6">
            {statusFilters.map(({ value, label }) => (
              <button
                key={value}
                onClick={() => setFilter(value)}
                className={cn(
                  'px-3 py-1.5 text-sm font-medium rounded-sm border transition-colors',
                  filter === value
                    ? 'bg-violet-600 text-white border-violet-600'
                    : 'bg-white text-gray-600 border-gray-200 hover:border-violet-300'
                )}
              >
                {label}
              </button>
            ))}
          </div>

          {/* Bookings List */}
          {isLoading ? (
            <div className="space-y-4">
              {Array.from({ length: 3 }).map((_, i) => (
                <div key={i} className="bg-white border border-gray-200 rounded-sm p-5">
                  <div className="flex gap-4">
                    <div className="w-24 h-20 skeleton rounded-sm flex-shrink-0" />
                    <div className="flex-1 space-y-2">
                      <div className="h-3 w-24 skeleton rounded-sm" />
                      <div className="h-5 w-48 skeleton rounded-sm" />
                      <div className="h-3 w-36 skeleton rounded-sm" />
                    </div>
                    <div className="h-5 w-20 skeleton rounded-sm" />
                  </div>
                </div>
              ))}
            </div>
          ) : filtered.length === 0 ? (
            <div className="text-center py-16 bg-white border border-gray-200 rounded-sm">
              <Calendar className="w-12 h-12 text-gray-300 mx-auto mb-4" />
              <h3 className="font-display font-semibold text-gray-900 text-lg">
                No bookings yet
              </h3>
              <p className="text-sm text-gray-500 mt-1">
                Your bookings will appear here after you book a space.
              </p>
              <Link href="/spaces">
                <Button variant="primary" size="md" className="mt-4">
                  Browse Spaces
                </Button>
              </Link>
            </div>
          ) : (
            <div className="space-y-4">
              {filtered.map((booking, index) => (
                <Link
                  key={booking.id}
                  href={`/bookings/${booking.id}`}
                  className="block bg-white border border-gray-200 rounded-sm p-5 hover:border-violet-200 transition-all animate-fade-in"
                  style={{ animationDelay: `${index * 50}ms` }}
                >
                  <div className="flex flex-col sm:flex-row gap-4">
                    {/* Space thumbnail */}
                    <div className="w-full sm:w-28 h-20 bg-gray-100 rounded-sm flex items-center justify-center flex-shrink-0 overflow-hidden">
                      {booking.space ? (
                        <span className="text-3xl">{getCategoryEmoji(booking.space.category)}</span>
                      ) : (
                        <span className="text-3xl">🏢</span>
                      )}
                    </div>

                    {/* Details */}
                    <div className="flex-1 min-w-0">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600">
                            {booking.space ? CATEGORY_LABELS[booking.space.category] : 'Space'}
                          </p>
                          <h3 className="font-display font-semibold text-gray-900 mt-0.5">
                            {booking.space?.title || 'Unknown Space'}
                          </h3>
                        </div>
                        <Badge status={booking.status} />
                      </div>

                      <div className="flex flex-wrap items-center gap-3 mt-2">
                        <span className="flex items-center text-xs text-gray-500">
                          <Calendar className="w-3.5 h-3.5 mr-1" />
                          {formatDateTime(booking.startTime)}
                        </span>
                        <span className="flex items-center text-xs text-gray-500">
                          <Clock className="w-3.5 h-3.5 mr-1" />
                          {booking.durationHours} {booking.durationHours === 1 ? 'hr' : 'hrs'}
                        </span>
                        {booking.space && (
                          <span className="flex items-center text-xs text-gray-500">
                            <MapPin className="w-3.5 h-3.5 mr-1" />
                            {booking.space.city}
                          </span>
                        )}
                      </div>

                      <div className="flex items-center justify-between mt-3 pt-3 border-t border-gray-100">
                        <span className="font-mono font-medium text-gray-900">
                          {formatINR(booking.totalAmount)}
                        </span>
                        <span className="font-mono text-[10px] text-gray-400">
                          ID: {booking.id.slice(0, 8).toUpperCase()}
                        </span>
                      </div>
                    </div>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
