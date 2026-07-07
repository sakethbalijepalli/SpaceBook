/* Shared constants + form shape for the listing wizard and its steps. */
import { CITY_LABELS, CATEGORY_LABELS } from '@/types';
import type { City, SpaceCategory } from '@/types';

export const cities = Object.entries(CITY_LABELS) as [City, string][];
export const categories = Object.entries(CATEGORY_LABELS) as [SpaceCategory, string][];

export const defaultAmenities = [
  'WiFi', 'Parking', 'AC', 'Sound System', 'Mirrors', 'Changing Rooms',
  'Projector', 'Acoustic Treatment', 'Ring Lights', 'Softboxes', 'Drum Kit',
  'PA System', 'Vocal Mics', 'Elevator Access', 'Yoga Mats',
];

export const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];

export interface ListingFormValues {
  title: string;
  category: SpaceCategory | '';
  city: City | '';
  address: string;
  description: string;
  pricePerHour: string;  // rupees, as entered
  minHours: string;
  maxCapacity: string;
  amenities: string[];
  rules: string;
  photos: { url: string; isCover: boolean; sortOrder: number; kind: 'image' | 'video' }[];
  availability: { enabled: boolean; openTime: string; closeTime: string }[];
}

/**
 * Creates the default listing form values.
 *
 * @returns The initial `ListingFormValues` object with empty text fields, default pricing and capacity values, and weekday availability entries.
 */
export function defaultListingForm(): ListingFormValues {
  return {
    title: '', category: '', city: '', address: '', description: '',
    pricePerHour: '', minHours: '1', maxCapacity: '', amenities: [], rules: '',
    photos: [],
    availability: days.map((_, i) => ({
      enabled: i >= 1 && i <= 5, openTime: '09:00', closeTime: '21:00',
    })),
  };
}

/** Update helper shared by step components. */
export type UpdateField = <K extends keyof ListingFormValues>(field: K, value: ListingFormValues[K]) => void;
