'use client';

import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import SpaceCard from '@/components/spaces/SpaceCard';
import { useFavorites } from '@/hooks/useFavorites';
import { Heart } from 'lucide-react';

/**
 * Renders the current user's saved (favorited) spaces.
 */
export default function FavoritesPage() {
  const { data, isLoading } = useFavorites();
  const favorites = data?.items ?? [];

  return (
    <AuthGuard>
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          {/* Header */}
          <div className="mb-6">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
              My Favorites
            </p>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
              Saved{' '}
              <span className="text-violet-600 underline decoration-2 underline-offset-4">
                spaces
              </span>
            </h1>
          </div>

          {/* Favorites Grid */}
          {isLoading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {Array.from({ length: 6 }).map((_, i) => (
                <div key={i} className="aspect-[4/3] skeleton rounded-sm" />
              ))}
            </div>
          ) : favorites.length === 0 ? (
            <div className="text-center py-16 bg-white border border-gray-200 rounded-sm">
              <Heart className="w-12 h-12 text-gray-300 mx-auto mb-4" />
              <h3 className="font-display font-semibold text-gray-900 text-lg">
                No favorites yet
              </h3>
              <p className="text-sm text-gray-500 mt-1">
                Tap the heart on any space to save it here.
              </p>
              <Link href="/spaces">
                <Button variant="primary" size="md" className="mt-4">
                  Browse Spaces
                </Button>
              </Link>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {favorites.map((favorite) => (
                <SpaceCard key={favorite.id} space={favorite.space} />
              ))}
            </div>
          )}
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
