/* ============================================================
   SpaceBook India — Shared TypeScript Types
   All types mirror the PostgreSQL schema from §4 of the spec.
   Monetary values are always `number` representing paise.
   ============================================================ */

// ─── Enums ──────────────────────────────────────────────────

export type UserRole = 'guest' | 'host' | 'admin';

export type SpaceCategory =
  | 'dance_studio'
  | 'music_rehearsal'
  | 'photography'
  | 'podcast'
  | 'event_hall';

export type City = 'hyderabad' | 'bangalore' | 'mumbai' | 'delhi_ncr';

export type BookingStatus =
  | 'pending'
  | 'confirmed'
  | 'cancelled_guest'
  | 'cancelled_host'
  | 'cancelled_admin'
  | 'completed'
  | 'refunded';

// ─── Display Maps ───────────────────────────────────────────

export const CATEGORY_LABELS: Record<SpaceCategory, string> = {
  dance_studio: 'Dance Studio',
  music_rehearsal: 'Music Rehearsal',
  photography: 'Photography Studio',
  podcast: 'Podcast Studio',
  event_hall: 'Event Hall',
};

export const CITY_LABELS: Record<City, string> = {
  hyderabad: 'Hyderabad',
  bangalore: 'Bangalore',
  mumbai: 'Mumbai',
  delhi_ncr: 'Delhi NCR',
};

export const BOOKING_STATUS_LABELS: Record<BookingStatus, string> = {
  pending: 'PENDING',
  confirmed: 'CONFIRMED',
  cancelled_guest: 'CANCELLED',
  cancelled_host: 'CANCELLED',
  cancelled_admin: 'CANCELLED',
  completed: 'COMPLETED',
  refunded: 'REFUNDED',
};

// ─── Entities ───────────────────────────────────────────────

export interface User {
  id: string;
  email: string | null;
  phone: string;
  fullName: string;
  role: UserRole;
  isVerified: boolean;
  avatarUrl: string | null;
  createdAt: string;
  updatedAt: string;
}

/** Media kind for a listing item — images and videos are both supported. */
export type MediaKind = 'image' | 'video';

export interface SpacePhoto {
  id: string;
  spaceId: string;
  url: string;
  isCover: boolean;
  sortOrder: number;
  /** Optional; when absent it is derived from the URL extension (see `isVideoUrl`). */
  kind?: MediaKind;
}

export interface AvailabilityWindow {
  id: string;
  spaceId: string;
  dayOfWeek: number; // 0=Sunday
  openTime: string;  // "HH:mm"
  closeTime: string; // "HH:mm"
}

export interface Space {
  id: string;
  hostId: string;
  title: string;
  description: string;
  category: SpaceCategory;
  city: City;
  address: string;
  latitude: number | null;
  longitude: number | null;
  pricePerHour: number; // paise
  minHours: number;
  maxCapacity: number;
  amenities: string[];
  rules: string | null;
  isActive: boolean;
  isApproved: boolean;
  coverPhotoUrl: string | null;
  photos: SpacePhoto[];
  availabilityWindows: AvailabilityWindow[];
  averageRating: number | null;
  reviewCount: number;
  host: Pick<User, 'id' | 'fullName' | 'avatarUrl'> | null;
  createdAt: string;
  updatedAt: string;
}

export interface Booking {
  id: string;
  spaceId: string;
  guestId: string;
  startTime: string;
  endTime: string;
  durationHours: number;
  totalAmount: number;   // paise
  platformFee: number;   // paise
  hostPayout: number;    // paise
  status: BookingStatus;
  razorpayOrderId: string | null;
  razorpayPaymentId: string | null;
  cancellationReason: string | null;
  cancelledAt: string | null;
  /** Server-authoritative flag: whether this booking already has a review. */
  hasReview?: boolean;
  space: Pick<Space, 'id' | 'title' | 'category' | 'city' | 'address' | 'coverPhotoUrl'> | null;
  guest: Pick<User, 'id' | 'fullName' | 'phone'> | null;
  createdAt: string;
  updatedAt: string;
}

export interface Review {
  id: string;
  bookingId: string;
  guestId: string;
  spaceId: string;
  rating: number;
  comment: string | null;
  guest: Pick<User, 'id' | 'fullName' | 'avatarUrl'> | null;
  createdAt: string;
}

export interface Favorite {
  id: string;
  spaceId: string;
  space: Space;
  createdAt: string;
}

// ─── API Envelope ───────────────────────────────────────────

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  error: ApiError | null;
  meta: {
    requestId: string;
    timestamp: string;
  };
}

export interface ApiError {
  code: string;
  message: string;
  field: string | null;
}

// ─── Pagination ─────────────────────────────────────────────

export interface PaginatedResponse<T> {
  items: T[];
  cursor: string | null;
  hasMore: boolean;
}

// ─── Search / Filter ────────────────────────────────────────

export interface SpaceSearchParams {
  city?: City;
  category?: SpaceCategory;
  date?: string;
  minGuests?: number;
  minPrice?: number;
  maxPrice?: number;
  amenities?: string[];
  sort?: 'price_asc' | 'price_desc' | 'rating' | 'newest';
  cursor?: string;
  limit?: number;
}

// ─── Availability ───────────────────────────────────────────

export interface TimeSlot {
  startTime: string; // "HH:mm"
  endTime: string;   // "HH:mm"
  isAvailable: boolean;
}

// ─── Auth ───────────────────────────────────────────────────

export interface AuthState {
  user: User | null;
  isAuthenticated: boolean;
  isLoading: boolean;
}

export interface OtpSendRequest {
  phone: string;
}

export interface OtpVerifyRequest {
  phone: string;
  otp: string;
}

export interface AuthTokens {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface AuthLoginResponse {
  user: User;
  isNewUser: boolean;
  expiresIn: number;
}

// ─── Booking Create ─────────────────────────────────────────

export interface BookingCreateRequest {
  spaceId: string;
  startTime: string;
  endTime: string;
  durationHours: number;
}

export interface BookingCreateResponse {
  bookingId: string;
  razorpayOrderId: string;
  amount: number;    // paise
  currency: string;
}

// ─── Review Create ───────────────────────────────────────────

export interface CreateReviewRequest {
  bookingId: string;
  rating: number;       // 1–5
  comment: string | null;
}

// ─── Profile Update ──────────────────────────────────────────

export interface UpdateProfileRequest {
  fullName: string;
  email?: string | null;
}

// ─── Space Create ────────────────────────────────────────────

export interface CreateSpaceRequest {
  title: string;
  category: SpaceCategory;
  city: City;
  address: string;
  description: string;
  pricePerHour: number;   // paise
  minHours: number;
  maxCapacity: number;
  amenities: string[];
  rules: string | null;
  availabilityWindows: { dayOfWeek: number; openTime: string; closeTime: string }[];
  photos: { url: string; isCover: boolean; sortOrder: number; kind?: MediaKind }[];
  coverPhotoUrl: string | null;
}

/** Result of presigning a direct-to-S3 photo upload. */
export interface PresignResponse {
  uploadUrl: string;
  publicUrl: string;
  key: string;
  expiresInSeconds: number;
}

/** An admin audit-trail entry, as returned by the admin audit-log endpoint. */
export interface AuditLogEntry {
  id: string;
  actorId: string;
  actorName: string | null;
  action: string;
  entityType: string;
  entityId: string | null;
  createdAt: string;
}
