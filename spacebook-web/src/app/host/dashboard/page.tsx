'use client';

import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import Badge from '@/components/ui/Badge';
import { useHostBookings } from '@/hooks/useBookings';
// TODO(#__): Replace with a host-scoped API call (e.g. spacesApi.getMySpaces()).
// Importing MOCK_SPACES directly for stat display is an architectural shortcut.
import { MOCK_SPACES } from '@/lib/mock-data';
import { formatINR, formatDate, getCategoryEmoji } from '@/lib/utils';
import {
  BarChart3, Calendar, DollarSign, Building2,
  ArrowRight, Plus, TrendingUp,
} from 'lucide-react';

export default function HostDashboard() {
  // TanStack Query — replaces the manual useEffect load.
  const { data, isLoading } = useHostBookings();
  const bookings = data?.items ?? [];

  // Derived stats
  const totalRevenue = bookings.reduce((sum, b) => sum + b.hostPayout, 0);
  const confirmedBookings = bookings.filter(b => b.status === 'confirmed').length;
  const activeListings = MOCK_SPACES.filter(s => s.isActive).length;

  return (
    <AuthGuard role="host">
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          {/* Header */}
          <div className="flex items-center justify-between mb-8">
            <div>
              <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
                Host Dashboard
              </p>
              <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
                Welcome back
              </h1>
            </div>
            <Link href="/host/spaces/new">
              <Button variant="primary" size="md">
                <Plus className="w-4 h-4 mr-2" />
                New Listing
              </Button>
            </Link>
          </div>

          {/* Stats Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-8">
            <div className="bg-white border border-gray-200 rounded-sm p-5">
              <div className="flex items-center justify-between mb-3">
                <p className="text-[10px] font-bold uppercase tracking-widest text-gray-500">
                  Total Revenue
                </p>
                <div className="w-8 h-8 bg-green-50 rounded-sm flex items-center justify-center">
                  <DollarSign className="w-4 h-4 text-green-600" />
                </div>
              </div>
              <p className="font-mono text-2xl font-semibold text-gray-900">
                {formatINR(totalRevenue)}
              </p>
              <div className="flex items-center mt-2 text-xs text-green-600">
                <TrendingUp className="w-3 h-3 mr-1" />
                <span className="font-mono font-medium">+12%</span>
                <span className="text-gray-400 ml-1">from last month</span>
              </div>
            </div>

            <div className="bg-white border border-gray-200 rounded-sm p-5">
              <div className="flex items-center justify-between mb-3">
                <p className="text-[10px] font-bold uppercase tracking-widest text-gray-500">
                  Active Bookings
                </p>
                <div className="w-8 h-8 bg-violet-50 rounded-sm flex items-center justify-center">
                  <Calendar className="w-4 h-4 text-violet-600" />
                </div>
              </div>
              <p className="font-mono text-2xl font-semibold text-gray-900">
                {confirmedBookings}
              </p>
              <p className="text-xs text-gray-400 mt-2">
                <span className="font-mono font-medium text-gray-600">{bookings.length}</span> total bookings
              </p>
            </div>

            <div className="bg-white border border-gray-200 rounded-sm p-5">
              <div className="flex items-center justify-between mb-3">
                <p className="text-[10px] font-bold uppercase tracking-widest text-gray-500">
                  Active Listings
                </p>
                <div className="w-8 h-8 bg-amber-50 rounded-sm flex items-center justify-center">
                  <Building2 className="w-4 h-4 text-amber-600" />
                </div>
              </div>
              <p className="font-mono text-2xl font-semibold text-gray-900">
                {activeListings}
              </p>
              <Link href="/host/spaces/new" className="text-xs text-violet-600 hover:text-violet-700 mt-2 inline-block">
                Add new listing →
              </Link>
            </div>
          </div>

          {/* Recent Bookings */}
          <div className="bg-white border border-gray-200 rounded-sm">
            <div className="flex items-center justify-between p-5 border-b border-gray-100">
              <h2 className="font-display font-semibold text-gray-900">
                Recent Bookings
              </h2>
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
                        {booking.space?.title} · {formatDate(booking.startTime)}
                      </p>
                    </div>

                    <div className="text-right flex-shrink-0">
                      <p className="font-mono text-sm font-medium text-gray-900">
                        {formatINR(booking.hostPayout)}
                      </p>
                      <Badge status={booking.status} className="mt-1" />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
