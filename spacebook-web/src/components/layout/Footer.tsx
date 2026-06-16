import Link from 'next/link';
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory } from '@/types';

const cities = Object.keys(CITY_LABELS) as City[];
const categories = Object.keys(CATEGORY_LABELS) as SpaceCategory[];

export default function Footer() {
  return (
    <footer className="bg-gray-900 text-gray-300 mt-auto">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8">
          {/* Brand */}
          <div>
            <div className="flex items-center space-x-2 mb-4">
              <div className="w-8 h-8 bg-violet-600 rounded-sm flex items-center justify-center text-white font-bold font-display text-lg">
                S
              </div>
              <span className="font-display text-xl font-bold tracking-tight text-white">
                SpaceBook
                <span className="text-violet-400 font-sans underline decoration-2 underline-offset-4 font-bold ml-0.5">
                  India
                </span>
              </span>
            </div>
            <p className="text-sm text-gray-400 leading-relaxed">
              Book professional creative studios by the hour across India. Dance, music, photography, podcast, and event spaces.
            </p>
          </div>

          {/* Cities */}
          <div>
            <h3 className="text-[10px] font-bold uppercase tracking-widest text-violet-400 mb-4">
              Cities
            </h3>
            <ul className="space-y-2">
              {cities.map((city) => (
                <li key={city}>
                  <Link
                    href={`/spaces?city=${city}`}
                    className="text-sm text-gray-400 hover:text-white transition-colors"
                  >
                    {CITY_LABELS[city]}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Categories */}
          <div>
            <h3 className="text-[10px] font-bold uppercase tracking-widest text-violet-400 mb-4">
              Spaces
            </h3>
            <ul className="space-y-2">
              {categories.map((cat) => (
                <li key={cat}>
                  <Link
                    href={`/spaces?category=${cat}`}
                    className="text-sm text-gray-400 hover:text-white transition-colors"
                  >
                    {CATEGORY_LABELS[cat]}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Links */}
          <div>
            <h3 className="text-[10px] font-bold uppercase tracking-widest text-violet-400 mb-4">
              Company
            </h3>
            <ul className="space-y-2">
              <li>
                <Link href="/about" className="text-sm text-gray-400 hover:text-white transition-colors">
                  About Us
                </Link>
              </li>
              <li>
                <Link href="/contact" className="text-sm text-gray-400 hover:text-white transition-colors">
                  Contact
                </Link>
              </li>
              <li>
                <Link href="/terms" className="text-sm text-gray-400 hover:text-white transition-colors">
                  Terms of Service
                </Link>
              </li>
              <li>
                <Link href="/privacy" className="text-sm text-gray-400 hover:text-white transition-colors">
                  Privacy Policy
                </Link>
              </li>
            </ul>
          </div>
        </div>

        <div className="border-t border-gray-800 mt-10 pt-6 flex flex-col sm:flex-row items-center justify-between">
          <p className="text-xs text-gray-500">
            © {new Date().getFullYear()} SpaceBook India. All rights reserved.
          </p>
          <p className="text-xs text-gray-500 mt-2 sm:mt-0">
            Made with ☕ in India
          </p>
        </div>
      </div>
    </footer>
  );
}
