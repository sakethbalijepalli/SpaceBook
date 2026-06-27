'use client';

import { useState } from 'react';
import { useSearchParams } from 'next/navigation';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import SpaceCard from '@/components/spaces/SpaceCard';
import Button from '@/components/ui/Button';
import { useSpacesSearch } from '@/hooks/useSpaces';
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory, SpaceSearchParams } from '@/types';
import { Search, SlidersHorizontal, X } from 'lucide-react';

const cities = Object.entries(CITY_LABELS) as [City, string][];
const categories = Object.entries(CATEGORY_LABELS) as [SpaceCategory, string][];
const sortOptions = [
  { value: 'newest', label: 'Newest' },
  { value: 'price_asc', label: 'Price: Low to High' },
  { value: 'price_desc', label: 'Price: High to Low' },
  { value: 'rating', label: 'Top Rated' },
] as const;

/**
 * Renders the browse-spaces page with city, category, and sort filters over the search results.
 */
export default function SpacesPageContent() {
  const searchParams = useSearchParams();
  const [showFilters, setShowFilters] = useState(false);

  const [filters, setFilters] = useState<SpaceSearchParams>({
    city: (searchParams.get('city') as City) || undefined,
    category: (searchParams.get('category') as SpaceCategory) || undefined,
    sort: 'newest',
  });

  // TanStack Query — replaces the manual useEffect/useState fetch.
  // placeholderData keeps the previous result visible while the new
  // filter result is loading (no empty-grid flash between filter changes).
  const { data, isLoading } = useSpacesSearch(filters);
  const spaces = data?.items ?? [];

  const updateFilter = (key: keyof SpaceSearchParams, value: string | undefined) => {
    setFilters(prev => ({ ...prev, [key]: value || undefined }));
  };

  const clearFilters = () => {
    setFilters({ sort: 'newest' });
  };

  const activeFilterCount = [filters.city, filters.category].filter(Boolean).length;

  return (
    <>
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          {/* Header */}
          <div className="mb-6">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
              Browse Spaces
            </p>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
              Find your perfect{' '}
              <span className="text-violet-600 underline decoration-2 underline-offset-4">
                studio
              </span>
            </h1>
          </div>

          {/* Filter Bar */}
          <div className="bg-white border border-gray-200 rounded-sm p-4 mb-6">
            <div className="flex flex-wrap items-center gap-3">
              {/* City Filter */}
              <select
                value={filters.city || ''}
                onChange={(e) => updateFilter('city', e.target.value)}
                className="border border-gray-300 rounded-sm px-3 py-2 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white"
              >
                <option value="">All Cities</option>
                {cities.map(([value, label]) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>

              {/* Category Filter */}
              <select
                value={filters.category || ''}
                onChange={(e) => updateFilter('category', e.target.value)}
                className="border border-gray-300 rounded-sm px-3 py-2 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white"
              >
                <option value="">All Types</option>
                {categories.map(([value, label]) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>

              {/* Sort */}
              <select
                value={filters.sort || 'newest'}
                onChange={(e) => updateFilter('sort', e.target.value)}
                className="border border-gray-300 rounded-sm px-3 py-2 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white"
              >
                {sortOptions.map(({ value, label }) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </select>

              {/* Mobile Filter Toggle */}
              <button
                className="sm:hidden flex items-center space-x-1 text-sm text-gray-600 border border-gray-300 rounded-sm px-3 py-2"
                onClick={() => setShowFilters(!showFilters)}
              >
                <SlidersHorizontal className="w-4 h-4" />
                <span>Filters</span>
                {activeFilterCount > 0 && (
                  <span className="bg-violet-600 text-white text-[10px] font-mono w-4 h-4 rounded-sm flex items-center justify-center">
                    {activeFilterCount}
                  </span>
                )}
              </button>

              {/* Clear Filters */}
              {activeFilterCount > 0 && (
                <button
                  className="flex items-center space-x-1 text-sm text-gray-500 hover:text-gray-700 transition-colors"
                  onClick={clearFilters}
                >
                  <X className="w-3.5 h-3.5" />
                  <span>Clear filters</span>
                </button>
              )}

              {/* Results Count */}
              <div className="ml-auto text-sm text-gray-500">
                <span className="font-mono font-medium text-gray-900">{spaces.length}</span> spaces found
              </div>
            </div>
          </div>

          {/* Results Grid */}
          {isLoading ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {Array.from({ length: 6 }).map((_, i) => (
                <div key={i} className="bg-white border border-gray-200 rounded-sm overflow-hidden">
                  <div className="aspect-[4/3] skeleton" />
                  <div className="p-4 space-y-3">
                    <div className="h-3 w-24 skeleton rounded-sm" />
                    <div className="h-5 w-48 skeleton rounded-sm" />
                    <div className="h-3 w-32 skeleton rounded-sm" />
                    <div className="h-5 w-20 skeleton rounded-sm mt-4" />
                  </div>
                </div>
              ))}
            </div>
          ) : spaces.length === 0 ? (
            <div className="text-center py-16">
              <Search className="w-12 h-12 text-gray-300 mx-auto mb-4" />
              <h3 className="font-display font-semibold text-gray-900 text-lg">
                No spaces found
              </h3>
              <p className="text-sm text-gray-500 mt-1">
                Try adjusting your filters or search in a different city.
              </p>
              <Button variant="outline" size="md" className="mt-4" onClick={clearFilters}>
                Clear all filters
              </Button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {spaces.map((space, index) => (
                <div key={space.id} className="animate-fade-in" style={{ animationDelay: `${index * 50}ms` }}>
                  <SpaceCard space={space} />
                </div>
              ))}
            </div>
          )}
        </div>
      </main>

      <Footer />
    </>
  );
}
