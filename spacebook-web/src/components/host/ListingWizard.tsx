'use client';

import { useState } from 'react';
import { z } from 'zod';
import Button from '@/components/ui/Button';
import type { CreateSpaceRequest, ApiResponse, Space } from '@/types';
import { cn, rupeesToPaise } from '@/lib/utils';
import { ChevronLeft, ChevronRight, Check } from 'lucide-react';
import {
  defaultListingForm, type ListingFormValues,
} from './listing-constants';
import { BasicsStep, DetailsStep, AvailabilityStep, ReviewStep } from './WizardSteps';

export { defaultListingForm } from './listing-constants';
export type { ListingFormValues } from './listing-constants';

const listingSchema = z.object({
  title: z.string().min(1),
  category: z.string().min(1),
  city: z.string().min(1),
  address: z.string().min(1),
  description: z.string().min(1),
  pricePerHour: z.number().int().positive(),
  minHours: z.number().int().positive(),
  maxCapacity: z.number().int().positive(),
  amenities: z.array(z.string()),
  rules: z.string().nullable(),
  photos: z.array(z.object({
    url: z.string(),
    isCover: z.boolean(),
    sortOrder: z.number().int(),
    kind: z.enum(['image', 'video']),
  })),
  coverPhotoUrl: z.string().nullable(),
  availabilityWindows: z.array(z.object({
    dayOfWeek: z.number().int().min(0).max(6),
    openTime: z.string(),
    closeTime: z.string(),
  }).refine(({ openTime, closeTime }) => closeTime > openTime, {
    message: 'Close time must be after open time',
  })),
});

type Step = 'basics' | 'details' | 'availability' | 'review';
const steps: { key: Step; label: string }[] = [
  { key: 'basics', label: 'Basic Info' },
  { key: 'details', label: 'Details & Photos' },
  { key: 'availability', label: 'Availability' },
  { key: 'review', label: 'Review & Submit' },
];

interface ListingWizardProps {
  mode: 'create' | 'edit';
  initialValues?: ListingFormValues;
  submitLabel: string;
  isSubmitting: boolean;
  onSubmit: (payload: CreateSpaceRequest) => Promise<ApiResponse<Space>>;
  onSuccess: () => void;
}

/**
 * Renders the listing creation and editing wizard.
 *
 * Manages local form state across four steps and submits the completed listing.
 *
 * @param mode - Controls the header text for create or edit flow.
 * @param initialValues - Initial form values to load into the wizard.
 * @param submitLabel - Label for the final submit button.
 * @param isSubmitting - Whether the final submit button is loading.
 * @param onSubmit - Called with the validated listing payload.
 * @param onSuccess - Called after a successful submission.
 */
export default function ListingWizard({
  mode, initialValues, submitLabel, isSubmitting, onSubmit, onSuccess,
}: ListingWizardProps) {
  const [currentStep, setCurrentStep] = useState<Step>('basics');
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [form, setForm] = useState<ListingFormValues>(initialValues ?? defaultListingForm());

  const update = <K extends keyof ListingFormValues>(field: K, value: ListingFormValues[K]) => {
    setForm(prev => ({ ...prev, [field]: value }));
  };

  const toggleAmenity = (amenity: string) => {
    setForm(prev => ({
      ...prev,
      amenities: prev.amenities.includes(amenity)
        ? prev.amenities.filter(a => a !== amenity)
        : [...prev.amenities, amenity],
    }));
  };

  const stepIndex = steps.findIndex(s => s.key === currentStep);
  const canGoNext = (): boolean => {
    if (currentStep === 'basics') {
      return Boolean(form.title.trim() && form.category && form.city && form.address.trim());
    }
    if (currentStep === 'details') {
      const price = Number(form.pricePerHour);
      const capacity = Number(form.maxCapacity);
      return (
        Boolean(form.description.trim()) &&
        Number.isInteger(price) && price > 0 &&
        Number.isInteger(capacity) && capacity > 0
      );
    }
    return true;
  };

  const handleSubmit = async () => {
    setSubmitError(null);
    try {
      const availabilityWindows = form.availability
        .map((d, i) => ({ ...d, dayOfWeek: i }))
        .filter(d => d.enabled)
        .map(({ dayOfWeek, openTime, closeTime }) => ({ dayOfWeek, openTime, closeTime }));

      const payload = listingSchema.parse({
        title: form.title.trim(),
        category: form.category,
        city: form.city,
        address: form.address.trim(),
        description: form.description.trim(),
        pricePerHour: rupeesToPaise(Number(form.pricePerHour)),
        minHours: Number(form.minHours) || 1,
        maxCapacity: Number(form.maxCapacity),
        amenities: form.amenities,
        rules: form.rules.trim() || null,
        photos: form.photos.map((p, i) => ({ url: p.url, isCover: p.isCover, sortOrder: i, kind: p.kind })),
        coverPhotoUrl: form.photos.find(p => p.isCover && p.kind === 'image')?.url
          ?? form.photos.find(p => p.kind === 'image')?.url ?? null,
        availabilityWindows,
      }) as CreateSpaceRequest;

      const res = await onSubmit(payload);
      if (res.success) onSuccess();
      else setSubmitError(res.error?.message ?? 'Something went wrong. Please try again.');
    } catch {
      setSubmitError('Something went wrong while saving your listing. Please try again.');
    }
  };

  return (
    <main className="flex-1 bg-gray-50">
      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="mb-8">
          <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
            {mode === 'edit' ? 'Edit Listing' : 'Create Listing'}
          </p>
          <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900">
            {mode === 'edit' ? 'Edit your' : 'List your'}{' '}
            <span className="text-violet-600 underline decoration-2 underline-offset-4">space</span>
          </h1>
        </div>

        {/* Step Indicator */}
        <div className="flex items-center mb-8">
          {steps.map((step, i) => (
            <div key={step.key} className="flex items-center flex-1 last:flex-initial">
              <div className="flex items-center">
                <div className={cn(
                  'w-8 h-8 rounded-sm flex items-center justify-center text-sm font-mono font-medium border transition-colors',
                  i < stepIndex
                    ? 'bg-violet-600 text-white border-violet-600'
                    : i === stepIndex
                      ? 'bg-white text-violet-600 border-violet-600'
                      : 'bg-gray-50 text-gray-400 border-gray-200'
                )}>
                  {i < stepIndex ? <Check className="w-4 h-4" /> : i + 1}
                </div>
                <span className={cn('ml-2 text-xs font-medium hidden sm:inline', i <= stepIndex ? 'text-gray-900' : 'text-gray-400')}>
                  {step.label}
                </span>
              </div>
              {i < steps.length - 1 && (
                <div className={cn('flex-1 h-px mx-4', i < stepIndex ? 'bg-violet-600' : 'bg-gray-200')} />
              )}
            </div>
          ))}
        </div>

        {/* Step Content */}
        <div className="bg-white border border-gray-200 rounded-sm p-6 sm:p-8 animate-fade-in">
          {currentStep === 'basics' && <BasicsStep form={form} update={update} />}
          {currentStep === 'details' && <DetailsStep form={form} update={update} toggleAmenity={toggleAmenity} />}
          {currentStep === 'availability' && <AvailabilityStep form={form} update={update} />}
          {currentStep === 'review' && <ReviewStep form={form} />}
        </div>

        {/* Navigation */}
        {submitError && <p className="mt-4 text-sm text-red-600 text-center">{submitError}</p>}
        <div className="flex items-center justify-between mt-6">
          <Button variant="ghost" size="md" disabled={stepIndex === 0} onClick={() => setCurrentStep(steps[stepIndex - 1].key)}>
            <ChevronLeft className="w-4 h-4 mr-1" />Back
          </Button>
          {stepIndex < steps.length - 1 ? (
            <Button variant="primary" size="md" disabled={!canGoNext()} onClick={() => setCurrentStep(steps[stepIndex + 1].key)}>
              Next<ChevronRight className="w-4 h-4 ml-1" />
            </Button>
          ) : (
            <Button variant="primary" size="lg" onClick={handleSubmit} isLoading={isSubmitting}>
              {submitLabel}
            </Button>
          )}
        </div>
      </div>
    </main>
  );
}
