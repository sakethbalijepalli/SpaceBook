'use client';

import { useState } from 'react';
import { useParams } from 'next/navigation';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Badge from '@/components/ui/Badge';
import Button from '@/components/ui/Button';
import ReviewForm from '@/components/reviews/ReviewForm';
import { useBooking, useCancelBooking } from '@/hooks/useBookings';
import { CATEGORY_LABELS, CITY_LABELS } from '@/types';
import {
  formatINR, formatDate, formatDuration, getCategoryEmoji,
} from '@/lib/utils';
import { ChevronLeft, Calendar, Clock, MapPin, CreditCard, ExternalLink } from 'lucide-react';

/**
 * Formats an ISO timestamp as a localized time string.
 *
 * @param iso - The ISO timestamp to format
 * @returns The time formatted for the `en-IN` locale with numeric hour, two-digit minute, and 12-hour clock
 */
function formatTime(iso: string): string {
  return new Date(iso).toLocaleTimeString('en-IN', {
    hour: 'numeric', minute: '2-digit', hour12: true,
  });
}

/**
 * Displays booking details, review actions, and cancellation controls for the current booking.
 *
 * @returns The booking detail page content, or a loading, not-found, or access-error state.
 */
export default function BookingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [confirmingCancel, setConfirmingCancel] = useState(false);
  const { data: booking, isLoading, isError } = useBooking(id ?? '');
  const { mutate: cancel, isPending: isCancelling } = useCancelBooking();

  const canCancel = booking?.status === 'pending' || booking?.status === 'confirmed';
  const isReviewable = booking?.status === 'confirmed' || booking?.status === 'completed';
  const canReview = isReviewable && !booking?.hasReview;

  if (isLoading) {
    return (
      <AuthGuard>
        <Navbar />
        <main className="flex-1 bg-gray-50">
          <div className="max-w-2xl mx-auto px-4 sm:px-6 py-8 space-y-4">
            <div className="h-4 w-28 skeleton rounded-sm" />
            <div className="h-8 w-56 skeleton rounded-sm" />
            <div className="h-24 skeleton rounded-sm" />
            <div className="h-32 skeleton rounded-sm" />
            <div className="h-28 skeleton rounded-sm" />
          </div>
        </main>
        <Footer />
      </AuthGuard>
    );
  }

  if (isError || !booking) {
    return (
      <AuthGuard>
        <Navbar />
        <main className="flex-1 bg-gray-50 flex items-center justify-center min-h-[60vh]">
          <div className="text-center">
            <h1 className="font-display text-2xl font-bold text-gray-900">Booking not found</h1>
            <p className="text-gray-500 mt-2 text-sm">This booking may not exist or you may not have access to it.</p>
            <Link href="/bookings">
              <Button variant="outline" size="md" className="mt-4">← My Bookings</Button>
            </Link>
          </div>
        </main>
        <Footer />
      </AuthGuard>
    );
  }

  const isConfirmed = booking.status === 'confirmed';

  return (
    <AuthGuard>
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-2xl mx-auto px-4 sm:px-6 py-8">
          <Link
            href="/bookings"
            className="inline-flex items-center text-sm text-gray-500 hover:text-violet-600 transition-colors mb-4"
          >
            <ChevronLeft className="w-4 h-4 mr-1" />
            My Bookings
          </Link>

          <div className="flex items-start justify-between gap-2 mb-6">
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900">
              {isConfirmed ? 'Booking Confirmed' : `Booking #${booking.id.slice(0, 8).toUpperCase()}`}
            </h1>
            <Badge status={booking.status} />
          </div>

          {/* Space */}
          <div className="bg-white border border-gray-200 rounded-sm p-5 mb-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-3">
                <span className="text-3xl">{getCategoryEmoji(booking.space?.category ?? '')}</span>
                <div>
                  {booking.space && (
                    <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600">
                      {CATEGORY_LABELS[booking.space.category]}
                    </p>
                  )}
                  <p className="font-display font-semibold text-gray-900 mt-0.5">
                    {booking.space?.title ?? 'Unknown Space'}
                  </p>
                  {booking.space?.city && (
                    <p className="flex items-center gap-1 text-xs text-gray-500 mt-0.5">
                      <MapPin className="w-3 h-3" />{CITY_LABELS[booking.space.city]}
                    </p>
                  )}
                </div>
              </div>
              <Link
                href={`/spaces/${booking.spaceId}`}
                className="text-gray-400 hover:text-violet-600 transition-colors"
                aria-label="View space"
              >
                <ExternalLink className="w-4 h-4" />
              </Link>
            </div>
          </div>

          {/* Details grid */}
          <div className="bg-white border border-gray-200 rounded-sm p-5 mb-4 grid grid-cols-2 gap-5">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400">Date</p>
              <p className="flex items-center gap-1 text-sm font-medium text-gray-900 mt-1">
                <Calendar className="w-3.5 h-3.5 text-gray-400" />
                {formatDate(booking.startTime)}
              </p>
            </div>
            <div>
              <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400">Time</p>
              <p className="flex items-center gap-1 text-sm font-medium text-gray-900 mt-1">
                <Clock className="w-3.5 h-3.5 text-gray-400" />
                {formatTime(booking.startTime)} – {formatTime(booking.endTime)}
              </p>
            </div>
            <div>
              <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400">Duration</p>
              <p className="font-mono text-sm text-gray-900 mt-1">{formatDuration(booking.durationHours)}</p>
            </div>
            <div>
              <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400">Booking ID</p>
              <p className="font-mono text-sm text-gray-900 mt-1">{booking.id.slice(0, 8).toUpperCase()}</p>
            </div>
          </div>

          {/* Price breakdown */}
          <div className="bg-white border border-gray-200 rounded-sm p-5 mb-4">
            <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400 mb-3">Payment Summary</p>
            <div className="space-y-2">
              <div className="flex justify-between text-sm">
                <span className="text-gray-500">Space cost</span>
                <span className="font-mono text-gray-900">{formatINR(booking.hostPayout)}</span>
              </div>
              <div className="flex justify-between text-sm">
                <span className="text-gray-500">Platform fee (10%)</span>
                <span className="font-mono text-gray-900">{formatINR(booking.platformFee)}</span>
              </div>
              <div className="border-t border-gray-100 pt-2 flex justify-between">
                <span className="font-semibold text-gray-900">Total</span>
                <span className="font-mono text-lg font-semibold text-gray-900">{formatINR(booking.totalAmount)}</span>
              </div>
            </div>
            {isConfirmed && booking.razorpayPaymentId && (
              <p className="flex items-center gap-1.5 text-xs text-gray-400 mt-3 pt-3 border-t border-gray-100">
                <CreditCard className="w-3 h-3" />
                Payment: <span className="font-mono">{booking.razorpayPaymentId}</span>
              </p>
            )}
          </div>

          {/* Cancellation reason */}
          {booking.cancellationReason && (
            <div className="bg-gray-50 border border-gray-200 rounded-sm px-4 py-3 mb-4">
              <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400">Cancellation reason</p>
              <p className="text-sm text-gray-700 mt-1">{booking.cancellationReason}</p>
            </div>
          )}

          {/* Review */}
          {canReview && (
            <div className="mb-4">
              <ReviewForm bookingId={booking.id} spaceId={booking.spaceId} />
            </div>
          )}
          {isReviewable && booking.hasReview && (
            <div className="bg-white border border-gray-200 rounded-sm px-4 py-3 mb-4">
              <p className="text-sm text-gray-600">You&apos;ve already reviewed this booking.</p>
            </div>
          )}

          {/* Actions */}
          <div className="flex flex-col sm:flex-row gap-3 mt-2">
            <Link href={`/spaces/${booking.spaceId}`} className="flex-1">
              <Button variant="outline" size="md" className="w-full">
                View Space
              </Button>
            </Link>
            {canCancel && (
              confirmingCancel ? (
                <div className="flex flex-1 gap-2">
                  <Button
                    variant="destructive"
                    size="md"
                    className="flex-1"
                    isLoading={isCancelling}
                    onClick={() => cancel(
                      { id: booking.id, reason: 'Cancelled by guest' },
                      { onSuccess: () => setConfirmingCancel(false) }
                    )}
                  >
                    Confirm cancel
                  </Button>
                  <Button variant="ghost" size="md" onClick={() => setConfirmingCancel(false)}>
                    Never mind
                  </Button>
                </div>
              ) : (
                <Button
                  variant="destructive"
                  size="md"
                  className="flex-1"
                  onClick={() => setConfirmingCancel(true)}
                >
                  Cancel Booking
                </Button>
              )
            )}
          </div>
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
