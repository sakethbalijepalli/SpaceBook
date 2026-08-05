'use client';

import Link from 'next/link';
import { useAuthStore } from '@/lib/auth';
import { useEffect, useState } from 'react';
import { cn } from '@/lib/utils';
import { Menu, X, Search, User } from 'lucide-react';
import Button from '@/components/ui/Button';

/**
 * Renders the main site navigation bar.
 *
 * @returns The navigation bar markup.
 */
export default function Navbar() {
  const { isAuthenticated, user, logout, hydrate } = useAuthStore();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    hydrate();
  }, [hydrate]);

  useEffect(() => {
    const handleScroll = () => setScrolled(window.scrollY > 8);
    window.addEventListener('scroll', handleScroll, { passive: true });
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  return (
    <nav
      className={cn(
        'sticky top-0 z-50 w-full transition-all duration-200',
        scrolled
          ? 'bg-white/95 backdrop-blur-sm border-b border-gray-200'
          : 'bg-white border-b border-gray-100'
      )}
    >
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Logo + Wordmark */}
          <Link href="/" className="flex items-center space-x-2">
            <div className="w-8 h-8 bg-violet-600 rounded-sm flex items-center justify-center text-white font-bold font-display text-lg">
              S
            </div>
            <span className="font-display text-xl font-bold tracking-tight text-gray-900">
              SpaceBook
              <span className="text-violet-600 font-sans underline decoration-2 underline-offset-4 font-bold ml-0.5">
                India
              </span>
            </span>
          </Link>

          {/* Desktop Nav */}
          <div className="hidden md:flex items-center space-x-6">
            <Link
              href="/spaces"
              className="flex items-center space-x-1 text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors"
            >
              <Search className="w-4 h-4" />
              <span>Browse Spaces</span>
            </Link>

            {isAuthenticated && user ? (
              <>
                {user.role === 'host' && (
                  <Link
                    href="/host/dashboard"
                    className="text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors"
                  >
                    Host Dashboard
                  </Link>
                )}
                {user.role === 'admin' && (
                  <Link
                    href="/admin"
                    className="text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors focus:outline-none focus:ring-2 focus:ring-violet-500"
                  >
                    Admin
                  </Link>
                )}
                <Link
                  href="/bookings"
                  className="text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors"
                >
                  My Bookings
                </Link>
                <Link
                  href="/favorites"
                  className="text-sm font-medium text-gray-600 hover:text-violet-600 transition-colors"
                >
                  Favorites
                </Link>
                <div className="flex items-center space-x-3">
                  <Link href="/profile" className="flex items-center space-x-2 hover:opacity-80 transition-opacity focus:outline-none focus:ring-2 focus:ring-violet-500">
                    <div className="w-8 h-8 bg-violet-100 rounded-sm flex items-center justify-center">
                      <User className="w-4 h-4 text-violet-600" />
                    </div>
                    <span className="text-sm font-medium text-gray-900">
                      {user.fullName.split(' ')[0]}
                    </span>
                  </Link>
                  <Button variant="ghost" size="sm" onClick={logout}>
                    Logout
                  </Button>
                </div>
              </>
            ) : (
              <div className="flex items-center space-x-3">
                <Link href="/login">
                  <Button variant="outline" size="sm">
                    Log In
                  </Button>
                </Link>
                <Link href="/login">
                  <Button variant="primary" size="sm">
                    List Your Space
                  </Button>
                </Link>
              </div>
            )}
          </div>

          {/* Mobile Menu Button */}
          <button
            className="md:hidden p-2 text-gray-600 hover:text-gray-900"
            onClick={() => setMobileOpen(!mobileOpen)}
            aria-label={mobileOpen ? 'Close menu' : 'Open menu'}
          >
            {mobileOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
          </button>
        </div>

        {/* Mobile Menu */}
        {mobileOpen && (
          <div className="md:hidden border-t border-gray-100 py-4 space-y-3 animate-fade-in">
            <Link
              href="/spaces"
              className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm"
              onClick={() => setMobileOpen(false)}
            >
              Browse Spaces
            </Link>
            {isAuthenticated && user ? (
              <>
                {user.role === 'host' && (
                  <Link
                    href="/host/dashboard"
                    className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm"
                    onClick={() => setMobileOpen(false)}
                  >
                    Host Dashboard
                  </Link>
                )}
                {user.role === 'admin' && (
                  <Link
                    href="/admin"
                    className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm focus:outline-none focus:ring-2 focus:ring-violet-500"
                    onClick={() => setMobileOpen(false)}
                  >
                    Admin
                  </Link>
                )}
                <Link
                  href="/bookings"
                  className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm"
                  onClick={() => setMobileOpen(false)}
                >
                  My Bookings
                </Link>
                <Link
                  href="/favorites"
                  className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm"
                  onClick={() => setMobileOpen(false)}
                >
                  Favorites
                </Link>
                <Link
                  href="/profile"
                  className="flex items-center space-x-2 px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-sm focus:outline-none focus:ring-2 focus:ring-violet-500"
                  onClick={() => setMobileOpen(false)}
                >
                  <User className="w-4 h-4 text-violet-600" />
                  <span>Profile</span>
                </Link>
                <button
                  className="block w-full text-left px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50 rounded-sm"
                  onClick={() => { logout(); setMobileOpen(false); }}
                >
                  Logout
                </button>
              </>
            ) : (
              <div className="px-3 pt-2 space-y-2">
                <Link href="/login" onClick={() => setMobileOpen(false)}>
                  <Button variant="primary" size="md" className="w-full">
                    Log In / Sign Up
                  </Button>
                </Link>
              </div>
            )}
          </div>
        )}
      </div>
    </nav>
  );
}
