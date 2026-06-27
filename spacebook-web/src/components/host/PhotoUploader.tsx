'use client';

import { useRef, useState } from 'react';
import Image from 'next/image';
import { uploadsApi } from '@/lib/api';
import { cn } from '@/lib/utils';
import { Upload, X, Star } from 'lucide-react';
import type { ListingFormValues, UpdateField } from './listing-constants';

type Photo = ListingFormValues['photos'][number];

/** Upload guards (server-side enforcement is a documented OQ-001 residual). */
const MAX_PHOTOS = 10;
const MAX_FILE_BYTES = 5 * 1024 * 1024; // 5 MB

interface PhotoUploaderProps {
  photos: Photo[];
  update: UpdateField;
}

/**
 * Lets a host upload listing photos via presigned S3 URLs, then reorder cover selection and
 * remove photos. The first uploaded photo becomes the cover by default.
 *
 * @param photos - The current photos in the listing form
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
    const oversized = selected.filter(f => f.size > MAX_FILE_BYTES);
    const withinSize = selected.filter(f => f.size <= MAX_FILE_BYTES);

    const remainingSlots = MAX_PHOTOS - photos.length;
    if (remainingSlots <= 0) {
      setError(`You can upload at most ${MAX_PHOTOS} photos.`);
      if (inputRef.current) inputRef.current.value = '';
      return;
    }

    const accepted = withinSize.slice(0, remainingSlots);
    const skipped = (selected.length - accepted.length);
    if (skipped > 0) {
      const reasons = [];
      if (oversized.length > 0) reasons.push(`${oversized.length} over 5 MB`);
      if (withinSize.length > remainingSlots) reasons.push(`max ${MAX_PHOTOS} photos`);
      setError(`Skipped ${skipped} file(s) (${reasons.join('; ')}).`);
    }
    if (accepted.length === 0) {
      if (inputRef.current) inputRef.current.value = '';
      return;
    }

    setUploading(true);
    const uploaded: Photo[] = [];
    try {
      // Uploads run sequentially; commit whatever succeeded even if a later file fails,
      // so already-stored photos aren't dropped and re-uploaded.
      for (const file of accepted) {
        const url = await uploadsApi.uploadPhoto(file);
        uploaded.push({ url, isCover: false, sortOrder: 0 });
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Upload failed. Please try again.');
    } finally {
      if (uploaded.length > 0) {
        const merged = [...photos, ...uploaded].map((p, i) => ({ ...p, sortOrder: i }));
        // Ensure exactly one cover photo.
        if (!merged.some(p => p.isCover) && merged.length > 0) {
          merged[0].isCover = true;
        }
        update('photos', merged);
      }
      setUploading(false);
      if (inputRef.current) inputRef.current.value = '';
    }
  };

  const setCover = (url: string) => {
    update('photos', photos.map(p => ({ ...p, isCover: p.url === url })));
  };

  const removePhoto = (url: string) => {
    const remaining = photos
      .filter(p => p.url !== url)
      .map((p, i) => ({ ...p, sortOrder: i }));
    if (!remaining.some(p => p.isCover) && remaining.length > 0) {
      remaining[0].isCover = true;
    }
    update('photos', remaining);
  };

  return (
    <div>
      <label className="block text-sm font-medium text-gray-700 mb-2">Photos</label>

      {photos.length > 0 && (
        <div className="grid grid-cols-3 gap-3 mb-3">
          {photos.map((photo) => (
            <div key={photo.url} className="relative group aspect-video rounded-sm overflow-hidden border border-gray-200">
              <Image src={photo.url} alt="Listing photo" fill sizes="200px" className="object-cover" unoptimized />
              <button
                type="button"
                onClick={() => removePhoto(photo.url)}
                aria-label="Remove photo"
                className="absolute top-1 right-1 p-1 bg-white/90 rounded-sm text-gray-700 hover:text-red-600 focus:outline-none focus:ring-2 focus:ring-violet-500"
              >
                <X className="w-3.5 h-3.5" />
              </button>
              <button
                type="button"
                onClick={() => setCover(photo.url)}
                aria-label={photo.isCover ? 'Cover photo' : 'Set as cover'}
                className={cn(
                  'absolute bottom-1 left-1 flex items-center gap-1 px-1.5 py-0.5 rounded-sm text-[10px] font-bold uppercase tracking-wide focus:outline-none focus:ring-2 focus:ring-violet-500',
                  photo.isCover ? 'bg-violet-600 text-white' : 'bg-white/90 text-gray-600'
                )}
              >
                <Star className={cn('w-3 h-3', photo.isCover && 'fill-current')} />
                {photo.isCover ? 'Cover' : 'Set cover'}
              </button>
            </div>
          ))}
        </div>
      )}

      <input
        ref={inputRef}
        type="file"
        accept="image/jpeg,image/png,image/webp"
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
          {uploading ? 'Uploading…' : 'Click to upload photos (JPG, PNG, WebP)'}
        </p>
      </button>

      {error && <p className="mt-2 text-sm text-red-600">{error}</p>}
    </div>
  );
}
