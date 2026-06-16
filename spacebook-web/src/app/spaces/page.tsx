import { Suspense } from 'react';
import SpacesPageContent from './SpacesPageContent';

export default function SpacesPage() {
  return (
    <Suspense>
      <SpacesPageContent />
    </Suspense>
  );
}
