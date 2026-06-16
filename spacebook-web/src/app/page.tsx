'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import SpaceCard from '@/components/spaces/SpaceCard';
import Button from '@/components/ui/Button';
import { MOCK_SPACES } from '@/lib/mock-data';
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory } from '@/types';
import { getCategoryEmoji } from '@/lib/utils';
import { Search, MapPin, Calendar, CreditCard, ArrowRight, Zap, Shield, Clock } from 'lucide-react';

const cities = Object.entries(CITY_LABELS) as [City, string][];
const categories = Object.entries(CATEGORY_LABELS) as [SpaceCategory, string][];

export default function HomePage() {
  const router = useRouter();
  const [selectedCity, setSelectedCity] = useState<City | ''>('');
  const [selectedCategory, setSelectedCategory] = useState<SpaceCategory | ''>('');

  const handleSearch = () => {
    const params = new URLSearchParams();
    if (selectedCity) params.set('city', selectedCity);
    if (selectedCategory) params.set('category', selectedCategory);
    router.push(`/spaces?${params.toString()}`);
  };

  const featuredSpaces = MOCK_SPACES.slice(0, 3);

  return (
    <>
      <Navbar />

      <main className="flex-1">
        {/* ─── Hero Section ──────────────────────────────────── */}
        <section className="relative bg-white border-b border-gray-100">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-24">
            <div className="max-w-3xl">
              {/* Eyebrow */}
              <p className="inline-flex items-center space-x-1 rounded-sm bg-violet-50 px-3 py-1 text-[10px] font-bold uppercase tracking-widest text-violet-700 border border-violet-100">
                <Zap className="w-3 h-3" />
                <span>Hourly Creative Studios on Demand</span>
              </p>

              {/* Heading */}
              <h1 className="font-display text-4xl font-bold tracking-tight text-gray-900 sm:text-5xl lg:text-6xl mt-4">
                Find Your{' '}
                <span className="text-violet-600 underline decoration-2 underline-offset-4">
                  Creator Space
                </span>
              </h1>

              {/* Subtitle */}
              <p className="mt-4 text-lg text-gray-500 max-w-2xl font-sans leading-relaxed">
                Book professional dance studios, music rooms, photography labs, podcast booths, and event halls by the hour across India.
              </p>
            </div>

            {/* ─── Search Bar ──────────────────────────────── */}
            <div className="mt-8 bg-white border border-gray-200 rounded-sm p-4 sm:p-6 max-w-3xl">
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                {/* City */}
                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-1.5">
                    City
                  </label>
                  <div className="relative">
                    <MapPin className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
                    <select
                      value={selectedCity}
                      onChange={(e) => setSelectedCity(e.target.value as City | '')}
                      className="w-full border border-gray-300 rounded-sm pl-9 pr-3 py-2.5 text-sm text-gray-900 font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 appearance-none bg-white"
                    >
                      <option value="">All Cities</option>
                      {cities.map(([value, label]) => (
                        <option key={value} value={value}>
                          {label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                {/* Category */}
                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-1.5">
                    Space Type
                  </label>
                  <div className="relative">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
                    <select
                      value={selectedCategory}
                      onChange={(e) => setSelectedCategory(e.target.value as SpaceCategory | '')}
                      className="w-full border border-gray-300 rounded-sm pl-9 pr-3 py-2.5 text-sm text-gray-900 font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 appearance-none bg-white"
                    >
                      <option value="">All Types</option>
                      {categories.map(([value, label]) => (
                        <option key={value} value={value}>
                          {label}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                {/* Search Button */}
                <div className="flex items-end">
                  <Button
                    variant="primary"
                    size="lg"
                    className="w-full"
                    onClick={handleSearch}
                  >
                    <Search className="w-4 h-4 mr-2" />
                    Search Spaces
                  </Button>
                </div>
              </div>
            </div>

            {/* Quick Stats */}
            <div className="mt-8 flex flex-wrap gap-6">
              <div className="flex items-center space-x-2">
                <div className="w-2 h-2 bg-green-500 rounded-sm" />
                <span className="text-sm text-gray-500 font-sans">
                  <span className="font-mono font-medium text-gray-900">4</span> cities live
                </span>
              </div>
              <div className="flex items-center space-x-2">
                <div className="w-2 h-2 bg-violet-500 rounded-sm" />
                <span className="text-sm text-gray-500 font-sans">
                  <span className="font-mono font-medium text-gray-900">5</span> space types
                </span>
              </div>
              <div className="flex items-center space-x-2">
                <div className="w-2 h-2 bg-amber-500 rounded-sm" />
                <span className="text-sm text-gray-500 font-sans">
                  Instant <span className="font-mono font-medium text-gray-900">UPI</span> payments
                </span>
              </div>
            </div>
          </div>
        </section>

        {/* ─── How It Works ──────────────────────────────── */}
        <section className="bg-gray-50 border-b border-gray-100">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-2">
              How It Works
            </p>
            <h2 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
              Book in 3 simple steps
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-8 mt-10">
              {[
                {
                  icon: Search,
                  step: '01',
                  title: 'Find Your Space',
                  description: 'Search by city, category, date, and capacity. Browse photos, amenities, and reviews.',
                },
                {
                  icon: Calendar,
                  step: '02',
                  title: 'Pick Your Slot',
                  description: 'Select your preferred date and hourly time slots. See real-time availability.',
                },
                {
                  icon: CreditCard,
                  step: '03',
                  title: 'Book & Pay',
                  description: 'Pay securely via UPI, card, or net banking. Get instant confirmation on WhatsApp.',
                },
              ].map(({ icon: Icon, step, title, description }) => (
                <div key={step} className="relative">
                  <div className="flex items-start space-x-4">
                    <div className="flex-shrink-0 w-10 h-10 bg-violet-50 border border-violet-100 rounded-sm flex items-center justify-center">
                      <Icon className="w-5 h-5 text-violet-600" />
                    </div>
                    <div>
                      <p className="font-mono text-xs text-violet-500 font-medium">{step}</p>
                      <h3 className="font-display font-semibold text-gray-900 mt-0.5">
                        {title}
                      </h3>
                      <p className="text-sm text-gray-500 mt-1 leading-relaxed">
                        {description}
                      </p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* ─── Featured Spaces ───────────────────────────── */}
        <section className="bg-white border-b border-gray-100">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
            <div className="flex items-center justify-between mb-8">
              <div>
                <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-2">
                  Featured Spaces
                </p>
                <h2 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl">
                  Popular picks this week
                </h2>
              </div>
              <Link href="/spaces" className="hidden sm:flex items-center text-sm font-medium text-violet-600 hover:text-violet-700 transition-colors">
                View all spaces
                <ArrowRight className="w-4 h-4 ml-1" />
              </Link>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {featuredSpaces.map((space) => (
                <SpaceCard key={space.id} space={space} />
              ))}
            </div>

            <div className="mt-8 text-center sm:hidden">
              <Link href="/spaces">
                <Button variant="outline" size="md">
                  View All Spaces
                  <ArrowRight className="w-4 h-4 ml-2" />
                </Button>
              </Link>
            </div>
          </div>
        </section>

        {/* ─── Browse by Category ────────────────────────── */}
        <section className="bg-gray-50 border-b border-gray-100">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-2">
              Browse by Category
            </p>
            <h2 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl mb-8">
              Every creative space you need
            </h2>

            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4">
              {categories.map(([value, label]) => (
                <Link key={value} href={`/spaces?category=${value}`}>
                  <div className="bg-white border border-gray-200 rounded-sm p-4 text-center hover:border-violet-300 hover:shadow-sm transition-all group">
                    <div className="text-3xl mb-2">{getCategoryEmoji(value)}</div>
                    <h3 className="font-display font-semibold text-sm text-gray-900 group-hover:text-violet-600 transition-colors">
                      {label}
                    </h3>
                  </div>
                </Link>
              ))}
            </div>
          </div>
        </section>

        {/* ─── Browse by City ────────────────────────────── */}
        <section className="bg-white border-b border-gray-100">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-2">
              Available Cities
            </p>
            <h2 className="font-display text-2xl font-bold tracking-tight text-gray-900 sm:text-3xl mb-8">
              Studios across India
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
              {cities.map(([value, label]) => {
                const spaceCount = MOCK_SPACES.filter(s => s.city === value).length;
                return (
                  <Link key={value} href={`/spaces?city=${value}`}>
                    <div className="bg-gray-50 border border-gray-200 rounded-sm p-5 hover:border-violet-300 hover:shadow-sm transition-all group">
                      <div className="flex items-center space-x-3">
                        <MapPin className="w-5 h-5 text-violet-500" />
                        <div>
                          <h3 className="font-display font-semibold text-gray-900 group-hover:text-violet-600 transition-colors">
                            {label}
                          </h3>
                          <p className="text-xs text-gray-500 mt-0.5">
                            <span className="font-mono font-medium">{spaceCount}</span>{' '}
                            {spaceCount === 1 ? 'space' : 'spaces'} available
                          </p>
                        </div>
                      </div>
                    </div>
                  </Link>
                );
              })}
            </div>
          </div>
        </section>

        {/* ─── Trust / CTA Section ───────────────────────── */}
        <section className="bg-gray-900">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-12 items-center">
              <div>
                <p className="text-[10px] font-bold uppercase tracking-widest text-violet-400 mb-2">
                  Why SpaceBook India?
                </p>
                <h2 className="font-display text-2xl font-bold tracking-tight text-white sm:text-3xl">
                  Built for Indian creators
                </h2>
                <p className="mt-3 text-gray-400 leading-relaxed">
                  No more phone calls, no more guesswork. Browse verified spaces, see real availability, book instantly, and pay via UPI.
                </p>

                <div className="mt-8 space-y-4">
                  {[
                    { icon: Shield, text: 'Verified spaces with real photos and reviews' },
                    { icon: Clock, text: 'Real-time availability — no back-and-forth' },
                    { icon: CreditCard, text: 'UPI, cards, net banking via Razorpay' },
                    { icon: Zap, text: 'Instant booking confirmation on WhatsApp' },
                  ].map(({ icon: Icon, text }) => (
                    <div key={text} className="flex items-center space-x-3">
                      <div className="w-8 h-8 bg-violet-600/20 rounded-sm flex items-center justify-center flex-shrink-0">
                        <Icon className="w-4 h-4 text-violet-400" />
                      </div>
                      <p className="text-sm text-gray-300">{text}</p>
                    </div>
                  ))}
                </div>
              </div>

              <div className="bg-gray-800 border border-gray-700 rounded-sm p-8">
                <h3 className="font-display text-xl font-bold text-white mb-2">
                  Got a space to list?
                </h3>
                <p className="text-sm text-gray-400 mb-6">
                  Turn your idle studio into income. List for free, get bookings, earn money.
                </p>
                <Link href="/login">
                  <Button variant="primary" size="lg" className="w-full">
                    List Your Space — It&apos;s Free
                    <ArrowRight className="w-4 h-4 ml-2" />
                  </Button>
                </Link>
                <p className="text-xs text-gray-500 mt-3 text-center">
                  10% platform fee only when you earn. No upfront costs.
                </p>
              </div>
            </div>
          </div>
        </section>
      </main>

      <Footer />
    </>
  );
}
