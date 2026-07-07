'use client';

import { useRef, useState } from 'react';
import Image from 'next/image';
import { uploadsApi } from '@/lib/api';
import { cn } from '@/lib/utils';
import { Upload, X, Star, Film } from 'lucide-react';
import type { ListingFormValues, UpdateField } from './listing-constants';

type Photo = ListingFormValues['photos'][number];

/** Upload guards — enforced server-side too (per-kind size + combined count). */
const MAX_PHOTOS = 15;
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;   // 5 MB
const MAX_VIDEO_BYTES = 50 * 1024 * 1024;  // 50 MB

const ACCEPT = 'image/jpeg,image/png,image/webp,video/mp4,video/webm,video/quicktime';

const fileKind = (file: File): Photo['kind'] => (file.type.startsWith('video/') ? 'video' : 'image');
const tooBig = (file: File): boolean =>
  file.size > (fileKind(file) === 'video' ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES);

/** Ensures at most one cover, always on an image (cards/hero render the cover via next/image). */
function ensureImageCover(list: Photo[]): Photo[] {
  if (list.some(p => p.isCover && p.kind === 'image')) return list;
  const firstImage = list.findIndex(p => p.kind === 'image');
  return list.map((p, i) => ({ ...p, isCover: i === firstImage }));
}

interface PhotoUploaderProps {
  photos: Photo[];
  update: UpdateField;
}

/**
 * Lets a host upload listing images and videos via presigned S3 URLs, choose the cover image, and
 * remove items. The first uploaded image becomes the cover by default; videos cannot be the cover.
 *
 * @param photos - The current media items in the listing form
 * @param update - Updates the `photos` field in the listing form
 */
export default function PhotoUploader({ photos, update }: PhotoUploaderProps) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleFiles = async (fileList: FileList | null) => {
    if (!fileList || fileList.length === 0) return;
    setError(null);

    const selected = Array.from(fileList);
    const withinSize = selected.filter(f => !tooBig(f));
    const oversized = selected.length - withinSize.length;

    const remainingSlots = MAX_PHOTOS - photos.length;
    if (remainingSlots <= 0) {
      setError(`You can add at most ${MAX_PHOTOS} photos or videos.`);
      if (inputRef.current) inputRef.current.value = '';
      return;
    }

    const accepted = withinSize.slice(0, remainingSlots);
    const skipped = selected.length - accepted.length;
    if (skipped > 0) {
      const reasons = [];
      if (oversized > 0) reasons.push(`${oversized} over the size limit (5 MB image / 50 MB video)`);
      if (withinSize.length > remainingSlots) reasons.push(`max ${MAX_PHOTOS} items`);
      setError(`Skipped ${skipped} file(s): ${reasons.join('; ')}.`);
    }
    if (accepted.length === 0) {
      if (inputRef.current) inputRef.current.value = '';
      return;
    }

    setUploading(true);
    const uploaded: Photo[] = [];
    try {
      // Uploads run sequentially; commit whatever succeeded even if a later file fails.
      for (const file of accepted) {
        const url = await uploadsApi.uploadPhoto(file);
        uploaded.push({ url, isCover: false, sortOrder: 0, kind: fileKind(file) });
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed. Please try again.');
    } finally {
      if (uploaded.length > 0) {
        const merged = ensureImageCover(
          [...photos, ...uploaded].map((p, i) => ({ ...p, sortOrder: i })),
        );
        update('photos', merged);
      }
      setUploading(false);
      if (inputRef.current) inputRef.current.value = '';
    }
  };

  const setCover = (url: string) => {
    update('photos', photos.map(p => ({ ...p, isCover: p.kind === 'image' && p.url === url })));
  };

  const removePhoto = (url: string) => {
    update('photos', ensureImageCover(
      photos.filter(p => p.url !== url).map((p, i) => ({ ...p, sortOrder: i })),
    ));
  };

  return (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-2">Photos &amp; Videos</label>

      {photos.length > 0 && (
        <div className="grid grid-cols-3 gap-3 mb-3">
          {photos.map((photo) => (
            <div key={photo.url} className="relative group aspect-video rounded-sm overflow-hidden border border-gray-200 bg-gray-900">
              {photo.kind === 'video' ? (
                <video src={photo.url} muted playsInline preload="metadata" className="w-full h-full object-cover" />
              ) : (
                <Image src={photo.url} alt="Listing photo" fill sizes="200px" className="object-cover" unoptimized />
              )}
              <button
                type="button"
                onClick={() => removePhoto(photo.url)}
                aria-label="Remove item"
                className="absolute top-1 right-1 p-1 bg-white/90 rounded-sm text-gray-700 hover:text-red-600 focus:outline-none focus:ring-2 focus:ring-violet-500"
              >
                <X className="w-3.5 h-3.5" />
              </button>
              {photo.kind === 'video' ? (
                <span className="absolute bottom-1 left-1 flex items-center gap-1 px-1.5 py-0.5 rounded-sm text-[10px] font-bold uppercase tracking-wide bg-black/70 text-white">
                  <Film className="w-3 h-3" /> Video
                </span>
              ) : (
                <button
                  type="button"
                  onClick={() => setCover(photo.url)}
                  aria-label={photo.isCover ? 'Cover photo' : 'Set as cover'}
                  className={cn(
                    'absolute bottom-1 left-1 flex items-center gap-1 px-1.5 py-0.5 rounded-sm text-[10px] font-bold uppercase tracking-wide focus:outline-none focus:ring-2 focus:ring-violet-500',
                    photo.isCover ? 'bg-violet-600 text-white' : 'bg-white/90 text-gray-600',
                  )}
                >
                  <Star className={cn('w-3 h-3', photo.isCover && 'fill-current')} />
                  {photo.isCover ? 'Cover' : 'Set cover'}
                </button>
              )}
            </div>
          ))}
        </div>
      )}

      <input
        ref={inputRef}
        type="file"
        accept={ACCEPT}
        multiple
        className="hidden"
        onChange={(e) => handleFiles(e.target.files)}
      />
      <button
        type="button"
        onClick={() => inputRef.current?.click()}
        disabled={uploading}
        className="w-full border-2 border-dashed border-gray-200 rounded-sm p-6 text-center bg-gray-50 hover:border-violet-300 transition-colors focus:outline-none focus:ring-2 focus:ring-violet-500 disabled:opacity-60"
      >
        <Upload className="w-6 h-6 text-gray-400 mx-auto mb-2" />
        <p className="text-sm text-gray-500">
          {uploading ? 'Uploading…' : 'Click to upload photos or videos (JPG/PNG/WebP · MP4/WebM/MOV)'}
        </p>
      </button>

      {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
    </div>
  );
}
