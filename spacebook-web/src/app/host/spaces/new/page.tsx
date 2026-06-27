'use client';

import { useRouter } from 'next/navigation';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import ListingWizard from '@/components/host/ListingWizard';
import { useCreateSpace } from '@/hooks/useSpaces';

/**
 * Renders the host create-listing page.
 *
 * @returns The create listing page content.
 */
export default function CreateListingPage() {
  const router = useRouter();
  const createSpace = useCreateSpace();

  return (
    <AuthGuard role="host">
      <Navbar />
      <ListingWizard
        mode="create"
        submitLabel="Submit Listing"
        isSubmitting={createSpace.isPending}
        onSubmit={(payload) => createSpace.mutateAsync(payload)}
        onSuccess={() => router.push('/host/dashboard')}
      />
      <Footer />
    </AuthGuard>
  );
}
