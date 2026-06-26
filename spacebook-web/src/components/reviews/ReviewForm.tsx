'use client';

import { useState } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import Button from '@/components/ui/Button';
import { useCreateReview } from '@/hooks/useSpaces';
import { cn } from '@/lib/utils';
import { Star } from 'lucide-react';

const reviewSchema = z.object({
  rating: z.number().int().min(1, 'Please select a star rating').max(5),
  comment: z.string().max(1000, 'Keep it under 1000 characters').optional(),
});

type ReviewFormValues = z.infer<typeof reviewSchema>;

interface ReviewFormProps {
  bookingId: string;
  spaceId: string;
}

/**
 * Renders a review form for a booking and space.
 *
 * @param bookingId - The booking being reviewed.
 * @param spaceId - The space associated with the review submission.
 */
export default function ReviewForm({ bookingId, spaceId }: ReviewFormProps) {
  const [submitted, setSubmitted] = useState(false);
  const [apiError, setApiError] = useState<string | null>(null);
  const createReview = useCreateReview(spaceId);

  const {
    handleSubmit, setValue, control, register,
    formState: { errors },
  } = useForm<ReviewFormValues>({
    resolver: zodResolver(reviewSchema),
    defaultValues: { rating: 0, comment: '' },
  });

  const rating = useWatch({ control, name: 'rating' });

  const onSubmit = handleSubmit(async (values) => {
    setApiError(null);
    const res = await createReview.mutateAsync({
      bookingId,
      rating: values.rating,
      comment: values.comment?.trim() || null,
    });
    if (res.success) {
      setSubmitted(true);
    } else {
      setApiError(res.error?.message ?? 'Could not submit your review. Please try again.');
    }
  });

  if (submitted) {
    return (
      <div className="bg-white border border-gray-200 rounded-sm p-5">
        <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
          Review submitted
        </p>
        <p className="text-sm text-gray-700">
          Thanks for sharing your experience — it helps other guests and the host.
        </p>
      </div>
    );
  }

  return (
    <form onSubmit={onSubmit} className="bg-white border border-gray-200 rounded-sm p-5">
      <p className="text-[10px] font-bold uppercase tracking-widest text-gray-400 mb-3">
        Leave a review
      </p>

      {/* Star rating */}
      <div className="flex items-center gap-1 mb-1" role="radiogroup" aria-label="Rating">
        {[1, 2, 3, 4, 5].map((n) => (
          <button
            key={n}
            type="button"
            aria-label={`${n} star${n > 1 ? 's' : ''}`}
            aria-checked={rating === n}
            role="radio"
            onClick={() => setValue('rating', n, { shouldValidate: true })}
            className="p-0.5 focus:outline-none focus:ring-2 focus:ring-violet-500 rounded-sm"
          >
            <Star
              className={cn(
                'w-6 h-6 transition-colors',
                n <= rating ? 'fill-amber-400 text-amber-400' : 'text-gray-300'
              )}
            />
          </button>
        ))}
      </div>
      {errors.rating && (
        <p className="text-xs text-red-600 mb-2">{errors.rating.message}</p>
      )}

      {/* Comment */}
      <textarea
        {...register('comment')}
        rows={3}
        placeholder="Tell others what the space was like… (optional)"
        className="w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans mt-2 focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 resize-none"
      />
      {errors.comment && (
        <p className="text-xs text-red-600 mt-1">{errors.comment.message}</p>
      )}

      {apiError && <p className="text-sm text-red-600 mt-3">{apiError}</p>}

      <Button
        type="submit"
        variant="primary"
        size="md"
        className="mt-4 w-full sm:w-auto"
        isLoading={createReview.isPending}
      >
        Submit Review
      </Button>
    </form>
  );
}
