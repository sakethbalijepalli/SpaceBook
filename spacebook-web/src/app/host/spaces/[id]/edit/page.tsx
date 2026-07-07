'use client';

import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import ListingWizard, { defaultListingForm } from '@/components/host/ListingWizard';
import type { ListingFormValues } from '@/components/host/ListingWizard';
import { useSpaceDetail, useUpdateSpace } from '@/hooks/useSpaces';
import { paiseToRupees, isVideoUrl } from '@/lib/utils';
import type { Space } from '@/types';

/**
 * Converts a space into edit form values.
 *
 * @param space - The space to map into the listing form shape.
 * @returns The form values for editing the space.
 */
function toFormValues(space: Space): ListingFormValues {
  const base = defaultListingForm();
  const availability = base.availability.map((day, i) => {
    const window = space.availabilityWindows.find((w) => w.dayOfWeek === i);
    return window
      ? { enabled: true, openTime: window.openTime, closeTime: window.closeTime }
      : { ...day, enabled: false };
  });

  return {
    title: space.title,
    category: space.category,
    city: space.city,
    address: space.address,
    description: space.description,
    pricePerHour: String(paiseToRupees(space.pricePerHour)),
    minHours: String(space.minHours),
    maxCapacity: String(space.maxCapacity),
    amenities: space.amenities ?? [],
    rules: space.rules ?? '',
    photos: (space.photos ?? []).map((p, i) => {
      const kind: 'image' | 'video' = p.kind ?? (isVideoUrl(p.url) ? 'video' : 'image');
      return {
        url: p.url,
        // Cover is always an image; never seed a video as cover.
        isCover: kind === 'image' && (space.coverPhotoUrl ? p.url === space.coverPhotoUrl : i === 0),
        sortOrder: i,
        kind,
      };
    }),
    availability,
  };
}

/**
 * Renders the host listing edit page.
 *
 * Shows a loading skeleton while the listing is being fetched, an unavailable state when the listing cannot be loaded, and the edit form prefilled with the listing's current values when available.
 */
export default function EditListingPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const { data: space, isLoading, isError } = useSpaceDetail(id ?? '');
  const updateSpace = useUpdateSpace(id ?? '');

  if (isLoading) {
    return (
      <AuthGuard role="host">
        <Navbar />
        <main className="flex-1 bg-gray-50">
          <div className="max-w-3xl mx-auto px-4 sm:px-6 py-8 space-y-4">
            <div className="h-4 w-28 skeleton rounded-sm" />
            <div className="h-8 w-56 skeleton rounded-sm" />
            <div className="h-64 skeleton rounded-sm" />
          </div>
        </main>
        <Footer />
      </AuthGuard>
    );
  }

  if (isError || !space) {
    return (
      <AuthGuard role="host">
        <Navbar />
        <main className="flex-1 bg-gray-50 flex items-center justify-center min-h-[60vh]">
          <div className="text-center">
            <h1 className="font-display text-2xl font-bold text-gray-900">Listing not found</h1>
            <p className="text-gray-500 mt-2 text-sm">This listing may not exist or you may not have access to it.</p>
            <Link href="/host/dashboard">
              <Button variant="outline" size="md" className="mt-4">← Host Dashboard</Button>
            </Link>
          </div>
        </main>
        <Footer />
      </AuthGuard>
    );
  }

  return (
    <AuthGuard role="host">
      <Navbar />
      <ListingWizard
        mode="edit"
        initialValues={toFormValues(space)}
        submitLabel="Save Changes"
        isSubmitting={updateSpace.isPending}
        onSubmit={(payload) => updateSpace.mutateAsync(payload)}
        onSuccess={() => router.push('/host/dashboard')}
      />
      <Footer />
    </AuthGuard>
  );
}
