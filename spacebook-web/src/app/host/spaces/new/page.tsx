'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { z } from 'zod';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory } from '@/types';
import { useCreateSpace } from '@/hooks/useSpaces';
import { cn } from '@/lib/utils';
import { ChevronLeft, ChevronRight, Upload, Clock, Check } from 'lucide-react';

const createSpaceSchema = z.object({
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
  availabilityWindows: z.array(z.object({
    dayOfWeek: z.number(),
    openTime: z.string(),
    closeTime: z.string(),
  })),
});

const cities = Object.entries(CITY_LABELS) as [City, string][];
const categories = Object.entries(CATEGORY_LABELS) as [SpaceCategory, string][];
const defaultAmenities = [
  'WiFi', 'Parking', 'AC', 'Sound System', 'Mirrors', 'Changing Rooms',
  'Projector', 'Acoustic Treatment', 'Ring Lights', 'Softboxes', 'Drum Kit',
  'PA System', 'Vocal Mics', 'Elevator Access', 'Yoga Mats',
];
const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

type Step = 'basics' | 'details' | 'availability' | 'review';
const steps: { key: Step; label: string }[] = [
  { key: 'basics', label: 'Basic Info' },
  { key: 'details', label: 'Details & Photos' },
  { key: 'availability', label: 'Availability' },
  { key: 'review', label: 'Review & Submit' },
];

export default function CreateListingPage() {
  const router = useRouter();
  const [currentStep, setCurrentStep] = useState<Step>('basics');
  const [submitError, setSubmitError] = useState<string | null>(null);
  const createSpace = useCreateSpace();

  const [form, setForm] = useState({
    title: '',
    category: '' as SpaceCategory | '',
    city: '' as City | '',
    address: '',
    description: '',
    pricePerHour: '',
    minHours: '1',
    maxCapacity: '',
    amenities: [] as string[],
    rules: '',
    availability: days.map((_, i) => ({
      enabled: i >= 1 && i <= 5,
      openTime: '09:00',
      closeTime: '21:00',
    })),
  });

  // Typed update helper — constrains keys to known form fields.
  const update = <K extends keyof typeof form>(field: K, value: (typeof form)[K]) => {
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

      const payload = createSpaceSchema.parse({
        title: form.title.trim(),
        category: form.category,
        city: form.city,
        address: form.address.trim(),
        description: form.description.trim(),
        pricePerHour: Number(form.pricePerHour) * 100, // rupees → paise
        minHours: Number(form.minHours) || 1,
        maxCapacity: Number(form.maxCapacity),
        amenities: form.amenities,
        rules: form.rules.trim() || null,
        availabilityWindows,
      });

      const res = await createSpace.mutateAsync(payload as Parameters<typeof createSpace.mutateAsync>[0]);
      if (res.success) {
        router.push('/host/dashboard');
      } else {
        setSubmitError(res.error?.message ?? 'Something went wrong. Please try again.');
      }
    } catch (err) {
      setSubmitError('Something went wrong while submitting your listing. Please try again.');
    }
  };

  return (
    <AuthGuard role="host">
      <Navbar />

      <main className="flex-1 bg-gray-50">
        <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          {/* Header */}
          <div className="mb-8">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
              Create Listing
            </p>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900">
              List your{' '}
              <span className="text-violet-600 underline decoration-2 underline-offset-4">
                space
              </span>
            </h1>
          </div>

          {/* Step Indicator */}
          <div className="flex items-center mb-8">
            {steps.map((step, i) => (
              <div key={step.key} className="flex items-center flex-1 last:flex-initial">
                <div className="flex items-center">
                  <div
                    className={cn(
                      'w-8 h-8 rounded-sm flex items-center justify-center text-sm font-mono font-medium border transition-colors',
                      i < stepIndex
                        ? 'bg-violet-600 text-white border-violet-600'
                        : i === stepIndex
                          ? 'bg-white text-violet-600 border-violet-600'
                          : 'bg-gray-50 text-gray-400 border-gray-200'
                    )}
                  >
                    {i < stepIndex ? <Check className="w-4 h-4" /> : i + 1}
                  </div>
                  <span
                    className={cn(
                      'ml-2 text-xs font-medium hidden sm:inline',
                      i <= stepIndex ? 'text-gray-900' : 'text-gray-400'
                    )}
                  >
                    {step.label}
                  </span>
                </div>
                {i < steps.length - 1 && (
                  <div
                    className={cn(
                      'flex-1 h-px mx-4',
                      i < stepIndex ? 'bg-violet-600' : 'bg-gray-200'
                    )}
                  />
                )}
              </div>
            ))}
          </div>

          {/* Step Content */}
          <div className="bg-white border border-gray-200 rounded-sm p-6 sm:p-8 animate-fade-in">
            {currentStep === 'basics' && (
              <div className="space-y-5">
                <Input
                  label="Space Title"
                  placeholder="e.g., Rhythm Factory Dance Studio"
                  value={form.title}
                  onChange={(e) => update('title', e.target.value)}
                />

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Category</label>
                  <select
                    value={form.category}
                    onChange={(e) => update('category', e.target.value as SpaceCategory | '')}
                    className="w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white"
                  >
                    <option value="">Select category</option>
                    {categories.map(([value, label]) => (
                      <option key={value} value={value}>{label}</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">City</label>
                  <select
                    value={form.city}
                    onChange={(e) => update('city', e.target.value as City | '')}
                    className="w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white"
                  >
                    <option value="">Select city</option>
                    {cities.map(([value, label]) => (
                      <option key={value} value={value}>{label}</option>
                    ))}
                  </select>
                </div>

                <Input
                  label="Full Address"
                  placeholder="Plot 42, Jubilee Hills Road No. 36, Hyderabad 500033"
                  value={form.address}
                  onChange={(e) => update('address', e.target.value)}
                />
              </div>
            )}

            {currentStep === 'details' && (
              <div className="space-y-5">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
                  <textarea
                    value={form.description}
                    onChange={(e) => update('description', e.target.value)}
                    rows={4}
                    placeholder="Describe your space — size, features, what makes it special..."
                    className="w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 resize-none"
                  />
                </div>

                <div className="grid grid-cols-2 gap-4">
                  <Input
                    label="Price per Hour (₹)"
                    type="number"
                    placeholder="1500"
                    value={form.pricePerHour}
                    onChange={(e) => update('pricePerHour', e.target.value)}
                    hint="Amount in INR"
                  />
                  <Input
                    label="Max Capacity"
                    type="number"
                    placeholder="30"
                    value={form.maxCapacity}
                    onChange={(e) => update('maxCapacity', e.target.value)}
                    hint="Number of people"
                  />
                </div>

                <Input
                  label="Minimum Booking Hours"
                  type="number"
                  placeholder="1"
                  value={form.minHours}
                  onChange={(e) => update('minHours', e.target.value)}
                />

                {/* Amenities */}
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">Amenities</label>
                  <div className="flex flex-wrap gap-2">
                    {defaultAmenities.map((amenity) => (
                      <button
                        key={amenity}
                        type="button"
                        onClick={() => toggleAmenity(amenity)}
                        className={cn(
                          'px-3 py-1.5 text-xs font-medium rounded-sm border transition-colors',
                          form.amenities.includes(amenity)
                            ? 'bg-violet-600 text-white border-violet-600'
                            : 'bg-white text-gray-600 border-gray-200 hover:border-violet-300'
                        )}
                      >
                        {amenity}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Photo Upload Placeholder */}
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-2">Photos</label>
                  <div className="border-2 border-dashed border-gray-200 rounded-sm p-8 text-center hover:border-violet-300 transition-colors cursor-pointer">
                    <Upload className="w-8 h-8 text-gray-300 mx-auto mb-2" />
                    <p className="text-sm text-gray-500">
                      Click to upload or drag and drop
                    </p>
                    <p className="text-xs text-gray-400 mt-1">
                      JPEG, PNG up to 5MB each · Max 10 photos
                    </p>
                  </div>
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Space Rules</label>
                  <textarea
                    value={form.rules}
                    onChange={(e) => update('rules', e.target.value)}
                    rows={2}
                    placeholder="Any rules guests should follow..."
                    className="w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 resize-none"
                  />
                </div>
              </div>
            )}

            {currentStep === 'availability' && (
              <div className="space-y-4">
                <p className="text-sm text-gray-500 mb-4">
                  Set your weekly availability. Guests can book hourly slots within these windows.
                </p>
                {days.map((day, i) => (
                  <div
                    key={day}
                    className={cn(
                      'flex items-center gap-4 p-3 rounded-sm border transition-colors',
                      form.availability[i].enabled ? 'border-gray-200 bg-white' : 'border-gray-100 bg-gray-50'
                    )}
                  >
                    <label className="flex items-center space-x-2 cursor-pointer w-28">
                      <input
                        type="checkbox"
                        checked={form.availability[i].enabled}
                        onChange={(e) => {
                          const updated = [...form.availability];
                          updated[i] = { ...updated[i], enabled: e.target.checked };
                          update('availability', updated);
                        }}
                        className="rounded-sm border-gray-300 text-violet-600 focus:ring-violet-500"
                      />
                      <span className={cn(
                        'text-sm font-medium',
                        form.availability[i].enabled ? 'text-gray-900' : 'text-gray-400'
                      )}>
                        {day.slice(0, 3)}
                      </span>
                    </label>

                    {form.availability[i].enabled ? (
                      <div className="flex items-center gap-2 flex-1">
                        <div className="flex items-center gap-1">
                          <Clock className="w-3.5 h-3.5 text-gray-400" />
                          <input
                            type="time"
                            value={form.availability[i].openTime}
                            onChange={(e) => {
                              const updated = [...form.availability];
                              updated[i] = { ...updated[i], openTime: e.target.value };
                              update('availability', updated);
                            }}
                            className="border border-gray-300 rounded-sm px-2 py-1 text-xs font-mono focus:outline-none focus:border-violet-500"
                          />
                        </div>
                        <span className="text-gray-400 text-xs">to</span>
                        <input
                          type="time"
                          value={form.availability[i].closeTime}
                          onChange={(e) => {
                            const updated = [...form.availability];
                            updated[i] = { ...updated[i], closeTime: e.target.value };
                            update('availability', updated);
                          }}
                          className="border border-gray-300 rounded-sm px-2 py-1 text-xs font-mono focus:outline-none focus:border-violet-500"
                        />
                      </div>
                    ) : (
                      <span className="text-xs text-gray-400">Closed</span>
                    )}
                  </div>
                ))}
              </div>
            )}

            {currentStep === 'review' && (
              <div className="space-y-4">
                <div className="bg-violet-50 border border-violet-100 rounded-sm p-4">
                  <p className="text-sm text-violet-700 font-medium">
                    Review your listing details before submitting. Your space will be reviewed by our team before going live.
                  </p>
                </div>

                <div className="space-y-3">
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">Title</span>
                    <span className="text-sm font-medium text-gray-900">{form.title || '—'}</span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">Category</span>
                    <span className="text-sm font-medium text-gray-900">
                      {form.category ? CATEGORY_LABELS[form.category] : '—'}
                    </span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">City</span>
                    <span className="text-sm font-medium text-gray-900">
                      {form.city ? CITY_LABELS[form.city] : '—'}
                    </span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">Price</span>
                    <span className="font-mono text-sm font-medium text-gray-900">
                      ₹{form.pricePerHour || '—'}/hr
                    </span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">Capacity</span>
                    <span className="font-mono text-sm font-medium text-gray-900">
                      {form.maxCapacity || '—'} people
                    </span>
                  </div>
                  <div className="flex justify-between py-2 border-b border-gray-100">
                    <span className="text-sm text-gray-500">Amenities</span>
                    <span className="text-sm font-medium text-gray-900">
                      {form.amenities.length > 0 ? form.amenities.join(', ') : '—'}
                    </span>
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Navigation Buttons */}
          {submitError && (
            <p className="mt-4 text-sm text-red-600 text-center">{submitError}</p>
          )}
          <div className="flex items-center justify-between mt-6">
            <Button
              variant="ghost"
              size="md"
              disabled={stepIndex === 0}
              onClick={() => setCurrentStep(steps[stepIndex - 1].key)}
            >
              <ChevronLeft className="w-4 h-4 mr-1" />
              Back
            </Button>

            {stepIndex < steps.length - 1 ? (
              <Button
                variant="primary"
                size="md"
                disabled={!canGoNext()}
                onClick={() => setCurrentStep(steps[stepIndex + 1].key)}
              >
                Next
                <ChevronRight className="w-4 h-4 ml-1" />
              </Button>
            ) : (
              <Button
                variant="primary"
                size="lg"
                onClick={handleSubmit}
                isLoading={createSpace.isPending}
              >
                Submit Listing
              </Button>
            )}
          </div>
        </div>
      </main>

      <Footer />
    </AuthGuard>
  );
}
