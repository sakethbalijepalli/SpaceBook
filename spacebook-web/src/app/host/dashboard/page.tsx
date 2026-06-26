'use client';

import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import HostListings from '@/components/host/HostListings';
import HostBookingsList from '@/components/host/HostBookingsList';
import { useHostBookings } from '@/hooks/useBookings';
import { useMySpaces } from '@/hooks/useSpaces';
import { formatINR } from '@/lib/utils';
import {
  Calendar, DollarSign, Building2,
  Plus,
} from 'lucide-react';

/**
 * Renders the host dashboard page.
 *
 * @returns The host dashboard layout with summary stats, listings, and bookings sections.
 */
export default function HostDashboard() {
  const { data: bookingsData } = useHostBookings();
  const { data: spacesData } = useMySpaces();

  const bookings = bookingsData?.items ?? [];
  const spaces = spacesData?.items ?? [];

  const revenueBookings = bookings.filter(
    b => b.status === 'confirmed' || b.status === 'completed',
  );
  const totalRevenue = revenueBookings.reduce((sum, b) => sum + b.hostPayout, 0);
  const confirmedBookings = bookings.filter(b => b.status === 'confirmed').length;
  const activeListings = spaces.filter(s => s.isActive).length;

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
              <p className="text-xs text-gray-400 mt-2">
                from <span className="font-mono font-medium text-gray-600">{revenueBookings.length}</span> confirmed &amp; completed bookings
              </p>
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

          {/* Listings & Bookings Sections */}
          <div className="space-y-6">
            <HostListings />
            <HostBookingsList />
          </div>
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
