'use client';

import Input from '@/components/ui/Input';
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory } from '@/types';
import { cn } from '@/lib/utils';
import { Upload, Clock } from 'lucide-react';
import {
  cities, categories, defaultAmenities, days,
  type ListingFormValues, type UpdateField,
} from './listing-constants';

const selectClass = 'w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 bg-white';
const areaClass = 'w-full border border-gray-300 rounded-sm px-3 py-2.5 text-sm font-sans focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500 resize-none';

/**
 * Collects the core listing details.
 *
 * @param form - The current listing form values
 * @param update - Updates a single listing field
 */
export function BasicsStep({ form, update }: { form: ListingFormValues; update: UpdateField }) {
  return (
    <div className="space-y-5">
      <Input label="Space Title" placeholder="e.g., Rhythm Factory Dance Studio"
        value={form.title} onChange={(e) => update('title', e.target.value)} />
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1">Category</label>
        <select value={form.category} onChange={(e) => update('category', e.target.value as SpaceCategory | '')} className={selectClass}>
          <option value="">Select category</option>
          {categories.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1">City</label>
        <select value={form.city} onChange={(e) => update('city', e.target.value as City | '')} className={selectClass}>
          <option value="">Select city</option>
          {cities.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </div>
      <Input label="Full Address" placeholder="Plot 42, Jubilee Hills Road No. 36, Hyderabad 500033"
        value={form.address} onChange={(e) => update('address', e.target.value)} />
    </div>
  );
}

/**
 * Collects listing details, pricing, amenities, photos, and house rules.
 *
 * @param form - The current listing form values
 * @param update - Updates a form field with the provided value
 * @param toggleAmenity - Toggles an amenity in the selected amenities list
 */
export function DetailsStep({
  form, update, toggleAmenity,
}: { form: ListingFormValues; update: UpdateField; toggleAmenity: (a: string) => void }) {
  return (
    <div className="space-y-5">
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
        <textarea value={form.description} onChange={(e) => update('description', e.target.value)} rows={4}
          placeholder="Describe your space — size, features, what makes it special..." className={areaClass} />
      </div>
      <div className="grid grid-cols-2 gap-4">
        <Input label="Price per Hour (₹)" type="number" placeholder="1500" hint="Amount in INR"
          value={form.pricePerHour} onChange={(e) => update('pricePerHour', e.target.value)} />
        <Input label="Max Capacity" type="number" placeholder="30" hint="Number of people"
          value={form.maxCapacity} onChange={(e) => update('maxCapacity', e.target.value)} />
      </div>
      <Input label="Minimum Booking Hours" type="number" placeholder="1"
        value={form.minHours} onChange={(e) => update('minHours', e.target.value)} />
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-2">Amenities</label>
        <div className="flex flex-wrap gap-2">
          {defaultAmenities.map((amenity) => (
            <button key={amenity} type="button" onClick={() => toggleAmenity(amenity)}
              className={cn(
                'px-3 py-1.5 text-xs font-medium rounded-sm border transition-colors',
                form.amenities.includes(amenity)
                  ? 'bg-violet-600 text-white border-violet-600'
                  : 'bg-white text-gray-600 border-gray-200 hover:border-violet-300'
              )}>
              {amenity}
            </button>
          ))}
        </div>
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-2">Photos</label>
        <div className="border-2 border-dashed border-gray-200 rounded-sm p-8 text-center hover:border-violet-300 transition-colors cursor-pointer">
          <Upload className="w-8 h-8 text-gray-300 mx-auto mb-2" />
          <p className="text-sm text-gray-500">Click to upload or drag and drop</p>
          <p className="text-xs text-gray-400 mt-1">JPEG, PNG up to 5MB each · Max 10 photos</p>
        </div>
      </div>
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-1">Space Rules</label>
        <textarea value={form.rules} onChange={(e) => update('rules', e.target.value)} rows={2}
          placeholder="Any rules guests should follow..." className={areaClass} />
      </div>
    </div>
  );
}

/**
 * Configures weekly booking availability.
 *
 * @param form - The current listing form values
 * @param update - Updates a field in the listing form
 */
export function AvailabilityStep({ form, update }: { form: ListingFormValues; update: UpdateField }) {
  const setDay = (i: number, patch: Partial<ListingFormValues['availability'][number]>) => {
    const updated = [...form.availability];
    updated[i] = { ...updated[i], ...patch };
    update('availability', updated);
  };
  return (
    <div className="space-y-4">
      <p className="text-sm text-gray-500 mb-4">
        Set your weekly availability. Guests can book hourly slots within these windows.
      </p>
      {days.map((day, i) => (
        <div key={day} className={cn(
          'flex items-center gap-4 p-3 rounded-sm border transition-colors',
          form.availability[i].enabled ? 'border-gray-200 bg-white' : 'border-gray-100 bg-gray-50'
        )}>
          <label className="flex items-center space-x-2 cursor-pointer w-28">
            <input type="checkbox" checked={form.availability[i].enabled}
              onChange={(e) => setDay(i, { enabled: e.target.checked })}
              className="rounded-sm border-gray-300 text-violet-600 focus:ring-violet-500" />
            <span className={cn('text-sm font-medium', form.availability[i].enabled ? 'text-gray-900' : 'text-gray-400')}>
              {day.slice(0, 3)}
            </span>
          </label>
          {form.availability[i].enabled ? (
            <div className="flex items-center gap-2 flex-1">
              <div className="flex items-center gap-1">
                <Clock className="w-3.5 h-3.5 text-gray-400" />
                <input type="time" value={form.availability[i].openTime}
                  onChange={(e) => setDay(i, { openTime: e.target.value })}
                  className="border border-gray-300 rounded-sm px-2 py-1 text-xs font-mono focus:outline-none focus:border-violet-500" />
              </div>
              <span className="text-gray-400 text-xs">to</span>
              <input type="time" value={form.availability[i].closeTime}
                onChange={(e) => setDay(i, { closeTime: e.target.value })}
                className="border border-gray-300 rounded-sm px-2 py-1 text-xs font-mono focus:outline-none focus:border-violet-500" />
            </div>
          ) : (
            <span className="text-xs text-gray-400">Closed</span>
          )}
        </div>
      ))}
    </div>
  );
}

/**
 * Shows a read-only summary of the listing details for review.
 */
export function ReviewStep({ form }: { form: ListingFormValues }) {
  return (
    <div className="space-y-4">
      <div className="bg-violet-50 border border-violet-100 rounded-sm p-4">
        <p className="text-sm text-violet-700 font-medium">
          Review your listing details before saving. Your space will be reviewed by our team before going live.
        </p>
      </div>
      <div className="space-y-3">
        <Row label="Title" value={form.title || '—'} />
        <Row label="Category" value={form.category ? CATEGORY_LABELS[form.category] : '—'} />
        <Row label="City" value={form.city ? CITY_LABELS[form.city] : '—'} />
        <Row label="Price" value={`₹${form.pricePerHour || '—'}/hr`} mono />
        <Row label="Capacity" value={`${form.maxCapacity || '—'} people`} mono />
        <Row label="Amenities" value={form.amenities.length > 0 ? form.amenities.join(', ') : '—'} />
      </div>
    </div>
  );
}

/**
 * Renders a label and value pair with consistent styling.
 *
 * @param label - The label to display on the left
 * @param value - The value to display on the right
 * @param mono - Whether to use monospace styling for the value
 */
function Row({ label, value, mono }: { label: string; value: string; mono?: boolean }) {
  return (
    <div className="flex justify-between py-2 border-b border-gray-100">
      <span className="text-sm text-gray-500">{label}</span>
      <span className={cn('text-sm font-medium text-gray-900', mono && 'font-mono')}>{value}</span>
    </div>
  );
}
