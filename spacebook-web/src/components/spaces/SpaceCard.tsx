import Link from 'next/link';
import Image from 'next/image';
import type { Space } from '@/types';
import { CATEGORY_LABELS, CITY_LABELS } from '@/types';
import { formatINR, getCategoryEmoji } from '@/lib/utils';
import { Star, Users, MapPin } from 'lucide-react';

interface SpaceCardProps {
  space: Space;
}

export default function SpaceCard({ space }: SpaceCardProps) {
  return (
    <Link href={`/spaces/${space.id}`}>
      <div className="bg-white border border-gray-200 rounded-sm overflow-hidden hover:border-violet-300 hover:shadow-sm transition-all group">
        {/* Cover Image */}
        <div className="aspect-[4/3] relative bg-gray-100 overflow-hidden">
          {space.coverPhotoUrl ? (
            <Image
              src={space.coverPhotoUrl}
              alt={space.title}
              fill
              className="object-cover group-hover:scale-[1.02] transition-transform duration-300"
              sizes="(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 33vw"
            />
          ) : (
            <div className="w-full h-full flex items-center justify-center text-4xl">
              {getCategoryEmoji(space.category)}
            </div>
          )}

          {/* Rating overlay */}
          {space.averageRating && (
            <div className="absolute top-3 right-3 bg-white/90 backdrop-blur-sm px-2 py-1 rounded-sm flex items-center space-x-1">
              <Star className="w-3.5 h-3.5 text-amber-500 fill-amber-500" />
              <span className="font-mono text-xs font-medium text-gray-900">
                {space.averageRating.toFixed(1)}
              </span>
            </div>
          )}
        </div>

        {/* Card Body */}
        <div className="p-4">
          <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600">
            {getCategoryEmoji(space.category)} {CATEGORY_LABELS[space.category]}
          </p>

          <h3 className="font-display font-semibold text-gray-900 mt-1 leading-tight">
            {space.title}
          </h3>

          <div className="flex items-center space-x-3 mt-2">
            <span className="flex items-center text-sm text-gray-500">
              <MapPin className="w-3.5 h-3.5 mr-1" />
              {CITY_LABELS[space.city]}
            </span>
            <span className="flex items-center text-sm text-gray-500">
              <Users className="w-3.5 h-3.5 mr-1" />
              Up to {space.maxCapacity}
            </span>
          </div>

          <div className="flex items-center justify-between mt-3 pt-3 border-t border-gray-100">
            <p className="font-mono font-medium text-gray-900">
              {formatINR(space.pricePerHour)}
              <span className="text-gray-400 font-sans text-xs">/hr</span>
            </p>
            {space.reviewCount > 0 && (
              <p className="text-xs text-gray-400">
                {space.reviewCount} {space.reviewCount === 1 ? 'review' : 'reviews'}
              </p>
            )}
          </div>
        </div>
      </div>
    </Link>
  );
}
