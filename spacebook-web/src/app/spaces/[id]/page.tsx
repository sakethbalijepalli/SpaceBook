'use client';

import { useState } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Image from 'next/image';
import MediaGallery from '@/components/spaces/MediaGallery';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import Button from '@/components/ui/Button';
import { bookingsApi } from '@/lib/api';
import { useAuthStore } from '@/lib/auth';
import { useSpaceDetail, useSpaceReviews, useSpaceAvailability } from '@/hooks/useSpaces';
import { useFavoriteIds, useToggleFavorite } from '@/hooks/useFavorites';
import { CATEGORY_LABELS } from '@/types';
import { formatINR, formatSlot, getCategoryEmoji, cn } from '@/lib/utils';
import { Star, MapPin, Users, Clock, ChevronLeft, Calendar, Heart,
  Wifi, Car, Wind, Music, Camera, Mic,
} from 'lucide-react';

/** Allowlist: only alphanumeric, hyphens, and underscores allowed in path-param IDs. */
const SAFE_ID_RE = /^[a-zA-Z0-9_-]+$/;


const amenityIcons: Record<string, React.ReactNode> = {
  'WiFi': <Wifi className="w-4 h-4" />,
  'Parking': <Car className="w-4 h-4" />,
  'AC': <Wind className="w-4 h-4" />,
  'Sound System': <Music className="w-4 h-4" />,
  'Softboxes': <Camera className="w-4 h-4" />,
  'Dynamic Mics': <Mic className="w-4 h-4" />,
};

/**
 * Renders the space details page and booking flow.
 *
 * Shows space information, reviews, available time slots, and initiates booking checkout for the selected date.
 *
 * @returns The space detail page UI.
 */
export default function SpaceDetailPage() {
  const params = useParams();
  const router = useRouter();
  const { isAuthenticated } = useAuthStore();
  const [isBooking, setIsBooking] = useState(false);
  const [selectedDate, setSelectedDate] = useState(() => {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    return tomorrow.toISOString().split('T')[0];
  });
  const [selectedSlots, setSelectedSlots] = useState<string[]>([]);

  const spaceId = params.id as string;
  const isValidId = SAFE_ID_RE.test(spaceId);

  // TanStack Query hooks — always called (Rules of Hooks) but disabled
  // when the ID is invalid so no network request is made.
  const { data: space, isLoading: spaceLoading } = useSpaceDetail(isValidId ? spaceId : '');
  const { data: reviewsData } = useSpaceReviews(isValidId ? spaceId : '');
  const { data: slotsData } = useSpaceAvailability(isValidId ? spaceId : '', selectedDate);
  const { data: favoriteIds } = useFavoriteIds();
  const toggleFavorite = useToggleFavorite();
  const isFavorited = favoriteIds?.has(spaceId) ?? false;

  const reviews = reviewsData?.items ?? [];
  const slots = slotsData ?? [];
  // Overall loading state: page skeleton shown while space is first loading
  const isLoading = spaceLoading || isBooking;

  // Guard against path traversal / URL injection via the id segment.
  // Placed AFTER hooks to comply with React Rules of Hooks.
  if (!isValidId) {
    return (
      <>
        <Navbar />
        <main className="flex-1 bg-gray-50 flex items-center justify-center min-h-[60vh]">
          <div className="text-center">
            <h1 className="font-display text-2xl font-bold text-gray-900">Invalid space ID</h1>
            <p className="text-gray-500 mt-2">The URL contains an invalid resource identifier.</p>
          </div>
        </main>
        <Footer />
      </>
    );
  }


  const toggleSlot = (startTime: string) => {
    setSelectedSlots(prev =>
      prev.includes(startTime)
        ? prev.filter(s => s !== startTime)
        : [...prev, startTime].sort()
    );
  };

  const totalHours = selectedSlots.length;
  const totalAmount = space ? space.pricePerHour * totalHours : 0;

  const loadRazorpay = () => {
    return new Promise((resolve) => {
      const script = document.createElement('script');
      script.src = 'https://checkout.razorpay.com/v1/checkout.js';
      script.onload = () => resolve(true);
      script.onerror = () => resolve(false);
      document.body.appendChild(script);
    });
  };

  const handleBookNow = async () => {
    if (!space) return;
    if (!isAuthenticated) {
      router.push('/login');
      return;
    }

    if (selectedSlots.length === 0) return;

    // Validate payment config BEFORE creating a booking, so a misconfigured frontend can't
    // leave a pending booking / held slot with no way to open checkout.
    const isMockMode = !process.env.NEXT_PUBLIC_API_URL;
    const razorpayKey = process.env.NEXT_PUBLIC_RAZORPAY_KEY_ID ?? '';
    if (!isMockMode && !razorpayKey) {
      alert('Payments are not configured yet. Please try again later.');
      return;
    }

    setIsBooking(true);

    try {
      const sorted = [...selectedSlots].sort();
      const startStr = sorted[0];
      const lastStartStr = sorted[sorted.length - 1];

      const startIso = `${selectedDate}T${startStr}:00+05:30`;
      const [lastH, lastM] = lastStartStr.split(':').map(Number);
      const endH = lastH + 1;
      const endStr = `${String(endH).padStart(2, '0')}:${String(lastM).padStart(2, '0')}`;
      const endIso = `${selectedDate}T${endStr}:00+05:30`;

      const res = await bookingsApi.create({
        spaceId,
        startTime: startIso,
        endTime: endIso,
        durationHours: totalHours,
      });

      if (!res.success) {
        alert(res.error?.message || 'Failed to initiate booking');
        setIsBooking(false);
        return;
      }

      const { bookingId, razorpayOrderId, amount } = res.data;

      // Mock mode (env-flag only — do NOT use razorpayOrderId prefix to decide flow,
      // as that string could be crafted to spoof the check).
      if (isMockMode) {
        const confirmRes = await bookingsApi.confirm(bookingId, 'pay_mock_' + Date.now());
        if (confirmRes.success) {
          router.push(`/bookings/${bookingId}`);
        } else {
          alert('Failed to confirm mock booking');
        }
        setIsBooking(false);
        return;
      }

      // Real Razorpay Checkout (key already validated before booking creation).
      const loaded = await loadRazorpay();
      if (!loaded) {
        alert('Failed to load Razorpay payment gateway');
        setIsBooking(false);
        return;
      }

      const options = {
        key: razorpayKey,
        amount: amount,
        currency: 'INR',
        name: 'SpaceBook India',
        description: `Booking for ${space.title}`,
        order_id: razorpayOrderId,
        handler: async function (response: {
          razorpay_payment_id: string;
          razorpay_order_id: string;
          razorpay_signature: string;
        }) {
          const confirmRes = await bookingsApi.confirm(
            bookingId, response.razorpay_payment_id, response.razorpay_signature
          );
          if (confirmRes.success) {
            router.push(`/bookings/${bookingId}`);
          } else {
            setIsBooking(false);
            alert('Payment confirmation failed. Please contact support.');
          }
        },
        prefill: {
          name: useAuthStore.getState().user?.fullName || '',
          contact: useAuthStore.getState().user?.phone || '',
        },
        theme: {
          color: '#7c3aed', // violet-600
        },
        modal: {
          ondismiss: function() {
            setIsBooking(false);
          }
        }
      };

      const rzp = new window.Razorpay(options);
      rzp.open();

    } catch (err) {
      if (process.env.NODE_ENV !== 'production') {
        console.error('[SpaceBook booking error]', err);
      }
      alert('An error occurred during checkout');
      setIsBooking(false);
    }
  };

  if (isLoading) {
    return (
      <>
        <Navbar />
        <main className="flex-1 bg-gray-50">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
            <div className="h-6 w-32 skeleton rounded-sm mb-4" />
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
              <div className="lg:col-span-2 space-y-4">
                <div className="aspect-[16/9] skeleton rounded-sm" />
                <div className="h-8 w-64 skeleton rounded-sm" />
                <div className="h-4 w-full skeleton rounded-sm" />
                <div className="h-4 w-3/4 skeleton rounded-sm" />
              </div>
              <div className="h-96 skeleton rounded-sm" />
            </div>
          </div>
        </main>
        <Footer />
      </>
    );
  }

  if (!space) {
    return (
      <>
        <Navbar />
        <main className="flex-1 bg-gray-50 flex items-center justify-center min-h-[60vh]">
          <div className="text-center">
            <h1 className="font-display text-2xl font-bold text-gray-900">Space not found</h1>
            <p className="text-gray-500 mt-2">This space may have been removed or doesn&apos;t exist.</p>
            <Link href="/spaces">
              <Button variant="outline" size="md" className="mt-4">
                Browse All Spaces
              </Button>
            </Link>
          </div>
        </main>
        <Footer />
      </>
    );
  }

  return (
    <>
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
          {/* Back link */}
          <Link
            href="/spaces"
            className="inline-flex items-center text-sm text-gray-500 hover:text-violet-600 transition-colors mb-4"
          >
            <ChevronLeft className="w-4 h-4 mr-1" />
            Back to spaces
          </Link>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
            {/* ─── Left Column: Details ──────────────── */}
            <div className="lg:col-span-2 space-y-6">
              {/* Photo */}
              <div className="aspect-[16/9] relative bg-gray-100 rounded-sm overflow-hidden">
                {space.coverPhotoUrl ? (
                  <Image
                    src={space.coverPhotoUrl}
                    alt={space.title}
                    fill
                    className="object-cover"
                    priority
                    sizes="(max-width: 1024px) 100vw, 66vw"
                  />
                ) : (
                  <div className="w-full h-full flex items-center justify-center text-6xl">
                    {getCategoryEmoji(space.category)}
                  </div>
                )}
              </div>

              {/* Media gallery — all uploaded images + videos except the cover (shown above) */}
              <MediaGallery photos={space.photos.filter(p => p.url !== space.coverPhotoUrl)} />

              {/* Title + Meta */}
              <div>
                <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
                  {getCategoryEmoji(space.category)} {CATEGORY_LABELS[space.category]}
                </p>
                <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
                  {space.title}
                </h1>
                <div className="flex flex-wrap items-center gap-4 mt-2">
                  <span className="flex items-center text-sm text-gray-500">
                    <MapPin className="w-4 h-4 mr-1" />
                    {space.address}
                  </span>
                  <span className="flex items-center text-sm text-gray-500">
                    <Users className="w-4 h-4 mr-1" />
                    Up to {space.maxCapacity} people
                  </span>
                  {space.averageRating && (
                    <span className="flex items-center text-sm text-gray-500">
                      <Star className="w-4 h-4 mr-1 text-amber-500 fill-amber-500" />
                      <span className="font-mono font-medium text-gray-900">{space.averageRating.toFixed(1)}</span>
                      <span className="ml-1">({space.reviewCount} reviews)</span>
                    </span>
                  )}
                </div>
              </div>

              {/* Description */}
              <div className="bg-white border border-gray-200 rounded-sm p-5">
                <h2 className="font-display font-semibold text-gray-900 mb-2">About this space</h2>
                <p className="text-sm text-gray-600 leading-relaxed">{space.description}</p>
              </div>

              {/* Amenities */}
              <div className="bg-white border border-gray-200 rounded-sm p-5">
                <h2 className="font-display font-semibold text-gray-900 mb-3">Amenities</h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                  {space.amenities.map((amenity) => (
                    <div
                      key={amenity}
                      className="flex items-center space-x-2 text-sm text-gray-700"
                    >
                      <div className="w-7 h-7 bg-violet-50 rounded-sm flex items-center justify-center text-violet-600 flex-shrink-0">
                        {amenityIcons[amenity] || <span className="text-xs">✓</span>}
                      </div>
                      <span>{amenity}</span>
                    </div>
                  ))}
                </div>
              </div>

              {/* Rules */}
              {space.rules && (
                <div className="bg-white border border-gray-200 rounded-sm p-5">
                  <h2 className="font-display font-semibold text-gray-900 mb-2">Space Rules</h2>
                  <p className="text-sm text-gray-600 leading-relaxed">{space.rules}</p>
                </div>
              )}

              {/* Host */}
              {space.host && (
                <div className="bg-white border border-gray-200 rounded-sm p-5">
                  <h2 className="font-display font-semibold text-gray-900 mb-3">Hosted by</h2>
                  <div className="flex items-center space-x-3">
                    <div className="w-10 h-10 bg-violet-100 rounded-sm flex items-center justify-center">
                      <span className="font-display font-bold text-violet-600">
                        {space.host.fullName.charAt(0)}
                      </span>
                    </div>
                    <div>
                      <p className="font-medium text-gray-900 text-sm">{space.host.fullName}</p>
                      <p className="text-xs text-gray-500">Verified Host</p>
                    </div>
                  </div>
                </div>
              )}

              {/* Reviews */}
              {reviews.length > 0 && (
                <div className="bg-white border border-gray-200 rounded-sm p-5">
                  <h2 className="font-display font-semibold text-gray-900 mb-4">
                    Reviews
                    <span className="ml-2 font-mono text-sm text-gray-500 font-normal">
                      ({reviews.length})
                    </span>
                  </h2>
                  <div className="space-y-4">
                    {reviews.map((review) => (
                      <div key={review.id} className="border-b border-gray-100 pb-4 last:border-0 last:pb-0">
                        <div className="flex items-center justify-between mb-1">
                          <div className="flex items-center space-x-2">
                            <div className="w-7 h-7 bg-gray-100 rounded-sm flex items-center justify-center">
                              <span className="text-xs font-medium text-gray-600">
                                {review.guest?.fullName?.charAt(0) || '?'}
                              </span>
                            </div>
                            <span className="text-sm font-medium text-gray-900">
                              {review.guest?.fullName || 'Guest'}
                            </span>
                          </div>
                          <div className="flex items-center space-x-1">
                            {Array.from({ length: 5 }).map((_, i) => (
                              <Star
                                key={i}
                                className={cn(
                                  'w-3.5 h-3.5',
                                  i < review.rating ? 'text-amber-500 fill-amber-500' : 'text-gray-200'
                                )}
                              />
                            ))}
                          </div>
                        </div>
                        {review.comment && (
                          <p className="text-sm text-gray-600 mt-1">{review.comment}</p>
                        )}
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* ─── Right Column: Booking Sidebar ─────── */}
            <div className="lg:col-span-1">
              <div className="sticky top-20 bg-white border border-gray-200 rounded-sm p-5 space-y-5">
                {/* Price */}
                <div className="flex items-baseline justify-between">
                  <div>
                    <span className="font-mono text-2xl font-semibold text-gray-900">
                      {formatINR(space.pricePerHour)}
                    </span>
                    <span className="text-gray-400 font-sans text-sm">/hr</span>
                  </div>
                  {space.minHours > 1 && (
                    <span className="text-xs text-gray-500">
                      Min. <span className="font-mono">{space.minHours}</span> hrs
                    </span>
                  )}
                </div>

                {/* Favorite toggle */}
                {isAuthenticated && (
                  <button
                    type="button"
                    onClick={() => toggleFavorite.mutate({ spaceId, isFavorited })}
                    disabled={toggleFavorite.isPending}
                    aria-pressed={isFavorited}
                    className="flex items-center gap-1.5 text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors focus:outline-none focus:ring-2 focus:ring-violet-500 rounded-sm -mx-2 px-2 py-1"
                  >
                    <Heart className={cn('w-4 h-4', isFavorited ? 'text-violet-600 fill-violet-600' : '')} />
                    {isFavorited ? 'Saved' : 'Save'}
                  </button>
                )}

                <div className="border-t border-gray-100" />

                {/* Date Picker */}
                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-1.5">
                    <Calendar className="w-3 h-3 inline mr-1" />
                    Select Date
                  </label>
                  <input
                    type="date"
                    value={selectedDate}
                    onChange={(e) => {
                      setSelectedDate(e.target.value);
                      setSelectedSlots([]);
                    }}
                    min={new Date().toISOString().split('T')[0]}
                    className="w-full border border-gray-300 rounded-sm px-3 py-2 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500"
                  />
                </div>

                {/* Time Slots */}
                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">
                    <Clock className="w-3 h-3 inline mr-1" />
                    Available Slots
                  </label>
                  <div className="grid grid-cols-3 gap-1.5 max-h-48 overflow-y-auto scrollbar-hide">
                    {slots.map((slot) => (
                      <button
                        key={slot.startTime}
                        disabled={!slot.isAvailable}
                        onClick={() => toggleSlot(slot.startTime)}
                        className={cn(
                          'px-2 py-1.5 text-xs font-mono rounded-sm border transition-colors',
                          !slot.isAvailable && 'bg-gray-50 text-gray-300 border-gray-100 cursor-not-allowed',
                          slot.isAvailable && !selectedSlots.includes(slot.startTime) &&
                            'border-gray-200 text-gray-700 hover:border-violet-300 hover:bg-violet-50',
                          selectedSlots.includes(slot.startTime) &&
                            'bg-violet-600 text-white border-violet-600'
                        )}
                      >
                        {formatSlot(slot.startTime)}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Summary */}
                {totalHours > 0 && (
                  <>
                    <div className="border-t border-gray-100" />
                    <div className="space-y-2">
                      <div className="flex justify-between text-sm">
                        <span className="text-gray-500">
                          {formatINR(space.pricePerHour)} × {totalHours} {totalHours === 1 ? 'hr' : 'hrs'}
                        </span>
                        <span className="font-mono font-medium text-gray-900">
                          {formatINR(totalAmount)}
                        </span>
                      </div>
                      <div className="flex justify-between text-sm">
                        <span className="text-gray-500">Platform fee (10%)</span>
                        <span className="font-mono font-medium text-gray-900">
                          {formatINR(Math.round(totalAmount * 0.1))}
                        </span>
                      </div>
                      <div className="border-t border-gray-100 pt-2 flex justify-between">
                        <span className="font-semibold text-gray-900">Total</span>
                        <span className="font-mono text-lg font-semibold text-gray-900">
                          {formatINR(Math.round(totalAmount * 1.1))}
                        </span>
                      </div>
                    </div>
                  </>
                )}

                {/* Book Button */}
                <Button
                  variant="primary"
                  size="lg"
                  className="w-full"
                  disabled={totalHours === 0}
                  onClick={handleBookNow}
                >
                  {totalHours === 0
                    ? 'Select time slots'
                    : isAuthenticated
                      ? 'Book Now'
                      : 'Log in to Book'}
                </Button>

                {!isAuthenticated && totalHours > 0 && (
                  <p className="text-xs text-gray-500 text-center">
                    You&apos;ll need to log in to complete your booking.
                  </p>
                )}
              </div>
            </div>
          </div>
        </div>
      </main>

      <Footer />
    </>
  );
}
