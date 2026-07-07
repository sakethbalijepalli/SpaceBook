'use client';

import Image from 'next/image';
import { isVideoUrl } from '@/lib/utils';
import type { SpacePhoto } from '@/types';

interface MediaGalleryProps {
  photos: SpacePhoto[];
}

/**
 * Renders a listing's uploaded media below the cover: images as optimized-off thumbnails and
 * videos with native playback controls. Media kind comes from `photo.kind` when present, otherwise
 * it is derived from the URL extension.
 *
 * @param photos - The listing's media items
 */
export default function MediaGallery({ photos }: MediaGalleryProps) {
  if (!photos || photos.length === 0) return null;

  return (
    <section className="mt-6">
      <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400 mb-2">Gallery</p>
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
        {photos.map((photo) => {
          const isVideo = photo.kind ? photo.kind === 'video' : isVideoUrl(photo.url);
          return (
            <div
              key={photo.id ?? photo.url}
              className="relative aspect-video rounded-sm overflow-hidden border border-gray-200 bg-gray-900"
            >
              {isVideo ? (
                <video
                  src={photo.url}
                  controls
                  preload="metadata"
                  className="w-full h-full object-cover"
                />
              ) : (
                <Image
                  src={photo.url}
                  alt="Listing media"
                  fill
                  sizes="(max-width: 640px) 50vw, 33vw"
                  className="object-cover"
                  unoptimized
                />
              )}
            </div>
          );
        })}
      </div>
    </section>
  );
}
