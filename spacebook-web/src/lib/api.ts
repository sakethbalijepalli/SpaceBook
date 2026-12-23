/* ============================================================
   SpaceBook India — API Client
   Typed fetch wrapper with mock data fallback.
   Uses the standard ApiResponse<T> envelope.
   ============================================================ */

import type {
  ApiResponse,
  Space,
  User,
  Booking,
  Review,
  Favorite,
  TimeSlot,
  SpaceSearchParams,
  PaginatedResponse,
  AuthLoginResponse,
  AuthTokens,
  CreateSpaceRequest,
  CreateReviewRequest,
  UpdateProfileRequest,
  AuditLogEntry,
  PresignResponse,
} from '@/types';
import { MOCK_SPACES, MOCK_BOOKINGS, MOCK_REVIEWS, MOCK_TIME_SLOTS } from './mock-data';

const API_BASE = process.env.NEXT_PUBLIC_API_URL || '';
export const USE_MOCK = !process.env.NEXT_PUBLIC_API_URL;

// Session store for mock-created spaces (cleared on page reload, same as other mock state).
const sessionSpaces: Space[] = [];
// IDs the host has deactivated this session — filtered out of My Listings (mirrors the
// backend soft-delete, where getHostSpaces only returns active spaces).
const sessionDeactivatedIds = new Set<string>();
// Edits applied to existing (seed or session) spaces this session, keyed by id.
const sessionSpaceOverrides = new Map<string, Space>();
// Space IDs the mock user has favorited this session.
const sessionFavoriteSpaceIds = new Set<string>();

// Resolve the current mock view of a space: an edit override wins, then a
/**
 * Resolves a mock space by ID from session overrides, session-created spaces, or seeded data.
 *
 * @param id - The space ID to look up
 * @returns The matching space, or `undefined` if no match is found
 */
function resolveMockSpace(id: string): Space | undefined {
  return sessionSpaceOverrides.get(id)
    ?? sessionSpaces.find(s => s.id === id)
    ?? MOCK_SPACES.find(s => s.id === id);
}

// ─── Safe ID validator ───────────────────────────────────────
// Allowlist: only alphanumeric, hyphens, and underscores permitted
// in path-parameter segments to prevent URL injection.
/**
 * Throws if an ID contains characters outside the safe allowlist (alphanumerics, hyphens, underscores).
 */
function assertSafeId(id: string): void {
  if (!/^[a-zA-Z0-9_-]+$/.test(id)) {
    throw new Error(`Invalid resource ID: "${id}"`);
  }
}

/**
 * Sends a JSON API request and normalizes the response into an `ApiResponse`.
 *
 * Includes `Content-Type: application/json` by default, sends credentials, and returns a structured error response for network failures, non-2xx responses, or invalid JSON.
 *
 * @param path - The request path appended to the API base URL
 * @param options - Additional request options
 * @returns The parsed API response or a failure envelope
 */

async function fetchApi<T>(
  path: string,
  options: RequestInit = {}
): Promise<ApiResponse<T>> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };

  // Wrap the full network + parse cycle so raw errors never bubble to callers.
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers,
      credentials: 'include',
    });
  } catch (networkErr) {
    console.error('[fetchApi] Network error:', networkErr);
    return {
      success: false,
      data: null!,
      error: {
        code: 'NETWORK_ERROR',
        message: 'A network error occurred. Please check your connection.',
        field: null,
      },
      meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
    };
  }

  if (!response.ok) {
    const errorBody = await response.json().catch(() => null);
    return {
      success: false,
      data: null!,
      error: errorBody?.error || {
        code: `HTTP_${response.status}`,
        message: response.statusText,
        field: null,
      },
      meta: {
        requestId: errorBody?.meta?.requestId || crypto.randomUUID(),
        timestamp: new Date().toISOString(),
      },
    };
  }

  try {
    return await response.json() as ApiResponse<T>;
  } catch (parseErr) {
    console.error('[fetchApi] JSON parse error:', parseErr);
    return {
      success: false,
      data: null!,
      error: { code: 'PARSE_ERROR', message: 'Invalid response from server.', field: null },
      meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
    };
  }
}

// ─── Mock Helpers ───────────────────────────────────────────

/** Wraps mock data in a successful `ApiResponse` envelope. */
function mockResponse<T>(data: T): ApiResponse<T> {
  return {
    success: true,
    data,
    error: null,
    meta: {
      requestId: crypto.randomUUID(),
      timestamp: new Date().toISOString(),
    },
  };
}

/** Wraps a list of items in a single-page `PaginatedResponse`. */
function mockPaginated<T>(items: T[]): PaginatedResponse<T> {
  return { items, cursor: null, hasMore: false };
}

// ─── Auth API ───────────────────────────────────────────────

export const authApi = {
  /** Exchanges a Firebase ID token for a SpaceBook session and user record. */
  verifyFirebaseToken: async (firebaseIdToken: string, fullName?: string): Promise<ApiResponse<AuthLoginResponse>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 800));
      return mockResponse({
        user: {
          id: 'mock-user-1',
          phone: '+919876543210',
          fullName: fullName || 'Mock User',
          email: null,
          role: 'host' as const,
          isVerified: true,
          avatarUrl: null,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        },
        isNewUser: false,
        expiresIn: 86400,
      });
    }
    return fetchApi('/api/v1/auth/firebase/verify', {
      method: 'POST',
      body: JSON.stringify({ firebaseIdToken, fullName }),
    });
  },

  /** Refreshes the current session's auth tokens. */
  refresh: async (): Promise<ApiResponse<AuthTokens>> => {
    return fetchApi('/api/v1/auth/refresh', { method: 'POST' });
  },

  /** Ends the current session server-side. */
  logout: async (): Promise<ApiResponse<{ message: string }>> => {
    if (USE_MOCK) {
      return mockResponse({ message: 'Logged out' });
    }
    return fetchApi('/api/v1/auth/logout', { method: 'POST' });
  },
};

// ─── Spaces API ─────────────────────────────────────────────

export const spacesApi = {
  /** Searches spaces by the given filter and sort params. */
  search: async (params: SpaceSearchParams): Promise<ApiResponse<PaginatedResponse<Space>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      let filtered = [...MOCK_SPACES];
      if (params.city) filtered = filtered.filter(s => s.city === params.city);
      if (params.category) filtered = filtered.filter(s => s.category === params.category);
      if (params.minGuests) filtered = filtered.filter(s => s.maxCapacity >= (params.minGuests || 0));
      if (params.minPrice) filtered = filtered.filter(s => s.pricePerHour >= (params.minPrice || 0));
      if (params.maxPrice) filtered = filtered.filter(s => s.pricePerHour <= (params.maxPrice || Infinity));
      if (params.sort === 'price_asc') filtered.sort((a, b) => a.pricePerHour - b.pricePerHour);
      if (params.sort === 'price_desc') filtered.sort((a, b) => b.pricePerHour - a.pricePerHour);
      if (params.sort === 'rating') filtered.sort((a, b) => (b.averageRating || 0) - (a.averageRating || 0));
      return mockResponse(mockPaginated(filtered));
    }
    const query = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null) {
        query.set(key, String(value));
      }
    });
    return fetchApi(`/api/v1/spaces?${query.toString()}`);
  },

  /** Fetches a single space by ID. */
  getById: async (id: string): Promise<ApiResponse<Space>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      const space = resolveMockSpace(id);
      if (!space) {
        return {
          success: false,
          data: null!,
          error: { code: 'NOT_FOUND', message: 'Space not found', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      return mockResponse(space);
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/spaces/${id}`);
  },

  /** Fetches available time slots for a space on a given date. */
  getAvailability: async (id: string, date: string): Promise<ApiResponse<TimeSlot[]>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      return mockResponse(MOCK_TIME_SLOTS);
    }
    assertSafeId(id);
    // Use URLSearchParams to encode the date parameter safely (prevents URL injection).
    const qs = new URLSearchParams({ date }).toString();
    return fetchApi(`/api/v1/spaces/${id}/availability?${qs}`);
  },

  /** Fetches the reviews for a space. */
  getReviews: async (spaceId: string): Promise<ApiResponse<PaginatedResponse<Review>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 200));
      const reviews = MOCK_REVIEWS.filter(r => r.spaceId === spaceId);
      return mockResponse(mockPaginated(reviews));
    }
    assertSafeId(spaceId);
    return fetchApi(`/api/v1/spaces/${spaceId}/reviews`);
  },

  /** Creates a new space listing for the current host. */
  create: async (payload: CreateSpaceRequest): Promise<ApiResponse<Space>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 500));
      const now = new Date().toISOString();
      const id = `s-${Date.now()}`;
      const space: Space = {
        id,
        hostId: 'mock-user-1',
        title: payload.title,
        description: payload.description,
        category: payload.category,
        city: payload.city,
        address: payload.address,
        latitude: null,
        longitude: null,
        pricePerHour: payload.pricePerHour,
        minHours: payload.minHours,
        maxCapacity: payload.maxCapacity,
        amenities: payload.amenities,
        rules: payload.rules,
        isActive: true,
        isApproved: false,
        coverPhotoUrl: payload.coverPhotoUrl ?? null,
        photos: payload.photos.map((p, i) => ({
          id: `${id}-p-${i}`, spaceId: id,
          url: p.url, isCover: p.isCover, sortOrder: p.sortOrder, kind: p.kind,
        })),
        availabilityWindows: payload.availabilityWindows.map((w, i) => ({
          id: `${id}-aw-${i}`, spaceId: id,
          dayOfWeek: w.dayOfWeek, openTime: w.openTime, closeTime: w.closeTime,
        })),
        averageRating: null,
        reviewCount: 0,
        host: null,
        createdAt: now,
        updatedAt: now,
      };
      sessionSpaces.unshift(space);
      return mockResponse(space);
    }
    return fetchApi('/api/v1/spaces', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  /** Fetches the current host's own active listings. */
  getMySpaces: async (): Promise<ApiResponse<PaginatedResponse<Space>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      const all = [...sessionSpaces, ...MOCK_SPACES]
        .filter(s => !sessionDeactivatedIds.has(s.id))
        .map(s => sessionSpaceOverrides.get(s.id) ?? s);
      return mockResponse(mockPaginated(all));
    }
    return fetchApi('/api/v1/spaces/mine');
  },

  /** Updates an existing space listing. */
  update: async (id: string, payload: CreateSpaceRequest): Promise<ApiResponse<Space>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 500));
      const current = resolveMockSpace(id);
      if (!current) {
        return {
          success: false,
          data: null!,
          error: { code: 'NOT_FOUND', message: 'Space not found', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      const updated: Space = {
        ...current,
        title: payload.title,
        description: payload.description,
        category: payload.category,
        city: payload.city,
        address: payload.address,
        pricePerHour: payload.pricePerHour,
        minHours: payload.minHours,
        maxCapacity: payload.maxCapacity,
        amenities: payload.amenities,
        rules: payload.rules,
        coverPhotoUrl: payload.coverPhotoUrl ?? null,
        photos: payload.photos.map((p, i) => ({
          id: `${id}-p-${i}`, spaceId: id,
          url: p.url, isCover: p.isCover, sortOrder: p.sortOrder, kind: p.kind,
        })),
        availabilityWindows: payload.availabilityWindows.map((w, i) => ({
          id: `${id}-aw-${i}`, spaceId: id,
          dayOfWeek: w.dayOfWeek, openTime: w.openTime, closeTime: w.closeTime,
        })),
        updatedAt: new Date().toISOString(),
      };
      const sIdx = sessionSpaces.findIndex(s => s.id === id);
      if (sIdx !== -1) sessionSpaces[sIdx] = updated;
      else sessionSpaceOverrides.set(id, updated);
      return mockResponse(updated);
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/spaces/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },

  /** Deactivates (soft-deletes) a space listing. */
  remove: async (id: string): Promise<ApiResponse<null>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      sessionDeactivatedIds.add(id);
      const idx = sessionSpaces.findIndex(s => s.id === id);
      if (idx !== -1) sessionSpaces.splice(idx, 1);
      return mockResponse(null);
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/spaces/${id}`, { method: 'DELETE' });
  },
};

// ─── Admin API ──────────────────────────────────────────────

export const adminApi = {
  /** Lists active listings awaiting admin approval. */
  getPendingSpaces: async (): Promise<ApiResponse<PaginatedResponse<Space>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      const pending = [...sessionSpaces, ...MOCK_SPACES].filter(s => !s.isApproved);
      return mockResponse(mockPaginated(pending));
    }
    return fetchApi('/api/v1/admin/spaces/pending');
  },

  /** Approves a pending listing and returns the updated space. */
  approveSpace: async (id: string): Promise<ApiResponse<Space>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      const current = resolveMockSpace(id);
      if (!current) {
        return {
          success: false,
          data: null!,
          error: { code: 'NOT_FOUND', message: 'Space not found', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      const updated: Space = { ...current, isApproved: true, updatedAt: new Date().toISOString() };
      const sIdx = sessionSpaces.findIndex(s => s.id === id);
      if (sIdx !== -1) sessionSpaces[sIdx] = updated;
      else sessionSpaceOverrides.set(id, updated);
      return mockResponse(updated);
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/admin/spaces/${id}/approve`, { method: 'PUT' });
  },

  /** Fetches the admin audit log, most recent first. */
  getAuditLog: async (): Promise<ApiResponse<PaginatedResponse<AuditLogEntry>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      return mockResponse(mockPaginated<AuditLogEntry>([]));
    }
    return fetchApi('/api/v1/admin/audit-log');
  },
};

// ─── Uploads API ────────────────────────────────────────────

export const uploadsApi = {
  /** Requests a presigned S3 PUT URL for a media upload (image or video). */
  presign: async (fileName: string, contentType: string, fileSize: number): Promise<ApiResponse<PresignResponse>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 200));
      return mockResponse({ uploadUrl: '', publicUrl: '', key: '', expiresInSeconds: 0 });
    }
    return fetchApi('/api/v1/uploads/presign', {
      method: 'POST',
      body: JSON.stringify({ fileName, contentType, contentLength: fileSize }),
    });
  },

  /** PUTs the file bytes directly to S3 via a presigned URL. Returns whether it succeeded. */
  uploadToS3: async (uploadUrl: string, file: File): Promise<boolean> => {
    try {
      const res = await fetch(uploadUrl, {
        method: 'PUT',
        body: file,
        headers: { 'Content-Type': file.type },
      });
      return res.ok;
    } catch (err) {
      console.error('[uploadToS3] Upload failed:', err);
      return false;
    }
  },

  /**
   * Convenience: presigns and uploads a media file, returning the URL it will be served from.
   * In mock mode no network call is made — a local object URL is returned so the wizard
   * round-trips offline.
   */
  uploadPhoto: async (file: File): Promise<string> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      return URL.createObjectURL(file);
    }
    const presigned = await uploadsApi.presign(file.name, file.type, file.size);
    if (!presigned.success) {
      throw new Error(presigned.error?.message ?? 'Could not start upload');
    }
    const ok = await uploadsApi.uploadToS3(presigned.data.uploadUrl, file);
    if (!ok) {
      throw new Error('Upload failed. Please try again.');
    }
    return presigned.data.publicUrl;
  },
};

// ─── Reviews API ────────────────────────────────────────────

export const reviewsApi = {
  /** Creates a review for a completed booking. */
  create: async (payload: CreateReviewRequest): Promise<ApiResponse<Review>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      const now = new Date().toISOString();
      const booking = MOCK_BOOKINGS.find(b => b.id === payload.bookingId);
      const review: Review = {
        id: `r-${Date.now()}`,
        bookingId: payload.bookingId,
        guestId: 'mock-user-1',
        spaceId: booking?.spaceId ?? MOCK_SPACES[0].id,
        rating: payload.rating,
        comment: payload.comment,
        guest: { id: 'mock-user-1', fullName: 'Mock User', avatarUrl: null },
        createdAt: now,
      };
      return mockResponse(review);
    }
    return fetchApi('/api/v1/reviews', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },
};

// ─── Favorites API ──────────────────────────────────────────

export const favoritesApi = {
  /** Fetches the current user's favorited spaces, most recently saved first. */
  getAll: async (): Promise<ApiResponse<PaginatedResponse<Favorite>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      const favSpaces = [...MOCK_SPACES, ...sessionSpaces].filter(s => sessionFavoriteSpaceIds.has(s.id));
      const favorites: Favorite[] = favSpaces.map(s => ({
        id: `fav-${s.id}`,
        spaceId: s.id,
        space: s,
        createdAt: new Date().toISOString(),
      }));
      return mockResponse(mockPaginated(favorites));
    }
    return fetchApi('/api/v1/favorites');
  },

  /** Fetches just the IDs of the current user's favorited spaces, for toggle-state lookups. */
  getIds: async (): Promise<ApiResponse<string[]>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 150));
      return mockResponse(Array.from(sessionFavoriteSpaceIds));
    }
    return fetchApi('/api/v1/favorites/ids');
  },

  /** Saves a space to the current user's favorites. */
  add: async (spaceId: string): Promise<ApiResponse<Favorite>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 200));
      const space = resolveMockSpace(spaceId);
      if (!space) {
        return {
          success: false,
          data: null!,
          error: { code: 'NOT_FOUND', message: 'Space not found', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      sessionFavoriteSpaceIds.add(spaceId);
      return mockResponse({ id: `fav-${spaceId}`, spaceId, space, createdAt: new Date().toISOString() });
    }
    assertSafeId(spaceId);
    return fetchApi('/api/v1/favorites', {
      method: 'POST',
      body: JSON.stringify({ spaceId }),
    });
  },

  /** Removes a space from the current user's favorites. */
  remove: async (spaceId: string): Promise<ApiResponse<null>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 200));
      sessionFavoriteSpaceIds.delete(spaceId);
      return mockResponse(null);
    }
    assertSafeId(spaceId);
    return fetchApi(`/api/v1/favorites/${spaceId}`, { method: 'DELETE' });
  },
};

// ─── Bookings API ───────────────────────────────────────────

export const bookingsApi = {
  /** Creates a pending booking and returns its Razorpay order details. */
  create: async (data: {
    spaceId: string;
    startTime: string;
    endTime: string;
    durationHours: number;
  }): Promise<ApiResponse<{ bookingId: string; razorpayOrderId: string; amount: number; currency: string }>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 500));
      const space = MOCK_SPACES.find(s => s.id === data.spaceId);
      const amount = (space?.pricePerHour || 100000) * data.durationHours;
      return mockResponse({
        bookingId: 'b-' + Date.now(),
        razorpayOrderId: 'order_' + Date.now(),
        amount,
        currency: 'INR',
      });
    }
    return fetchApi('/api/v1/bookings', {
      method: 'POST',
      body: JSON.stringify(data),
    });
  },

  /** Fetches the current guest's own bookings. */
  getMyBookings: async (): Promise<ApiResponse<PaginatedResponse<Booking>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      return mockResponse(mockPaginated(MOCK_BOOKINGS));
    }
    return fetchApi('/api/v1/bookings/me');
  },

  /** Fetches a single booking by ID, flagged with whether it has a review. */
  getById: async (id: string): Promise<ApiResponse<Booking>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 300));
      const booking = MOCK_BOOKINGS.find(b => b.id === id);
      if (!booking) {
        return {
          success: false,
          data: null!,
          error: { code: 'NOT_FOUND', message: 'Booking not found', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      const hasReview = MOCK_REVIEWS.some(r => r.bookingId === booking.id);
      return mockResponse({ ...booking, hasReview });
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/bookings/${id}`);
  },

  /** Cancels a booking with the given reason. */
  cancel: async (id: string, reason: string): Promise<ApiResponse<Booking>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 500));
      const booking = MOCK_BOOKINGS.find(b => b.id === id);
      if (booking) {
        return mockResponse({ ...booking, status: 'cancelled_guest', cancellationReason: reason });
      }
      return {
        success: false,
        data: null!,
        error: { code: 'NOT_FOUND', message: 'Booking not found', field: null },
        meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
      };
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/bookings/${id}/cancel`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
  },

  /** Fetches incoming bookings for the current host's spaces. */
  getHostBookings: async (): Promise<ApiResponse<PaginatedResponse<Booking>>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      return mockResponse(mockPaginated(MOCK_BOOKINGS));
    }
    return fetchApi('/api/v1/bookings/host');
  },

  /** Confirms a booking after a successful Razorpay payment. */
  confirm: async (id: string, razorpayPaymentId: string, razorpaySignature?: string): Promise<ApiResponse<Booking>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      const existing = MOCK_BOOKINGS.find(b => b.id === id);
      // Dynamically-created mock bookings won't be in MOCK_BOOKINGS — synthesize one.
      const now = new Date().toISOString();
      const booking: Booking = existing ?? {
        id,
        spaceId: MOCK_SPACES[0].id,
        guestId: 'mock-user-1',
        startTime: now,
        endTime: new Date(Date.now() + 3600000).toISOString(),
        durationHours: 1,
        totalAmount: 165000,
        platformFee: 15000,
        hostPayout: 150000,
        status: 'pending',
        razorpayOrderId: 'order_mock',
        razorpayPaymentId: null,
        cancellationReason: null,
        cancelledAt: null,
        guest: null,
        createdAt: now,
        updatedAt: now,
        space: {
          id: MOCK_SPACES[0].id,
          title: MOCK_SPACES[0].title,
          category: MOCK_SPACES[0].category,
          city: MOCK_SPACES[0].city,
          address: MOCK_SPACES[0].address,
          coverPhotoUrl: MOCK_SPACES[0].coverPhotoUrl ?? null,
        },
      };
      return mockResponse({ ...booking, status: 'confirmed', razorpayPaymentId });
    }
    assertSafeId(id);
    return fetchApi(`/api/v1/bookings/${id}/confirm`, {
      method: 'POST',
      body: JSON.stringify({ razorpayPaymentId, razorpaySignature }),
    });
  },
};

// ─── Users API ──────────────────────────────────────────────

export const usersApi = {
  /** Fetches the currently authenticated user's profile. */
  getMe: async (): Promise<ApiResponse<User>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 200));
      const userJson = typeof window !== 'undefined' ? localStorage.getItem('sb_user') : null;
      if (!userJson) {
        return {
          success: false, data: null!,
          error: { code: 'UNAUTHORIZED', message: 'Not logged in', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      return mockResponse(JSON.parse(userJson) as User);
    }
    return fetchApi('/api/v1/users/me');
  },

  /** Updates the current user's profile. */
  updateMe: async (payload: UpdateProfileRequest): Promise<ApiResponse<User>> => {
    if (USE_MOCK) {
      await new Promise(r => setTimeout(r, 400));
      const userJson = typeof window !== 'undefined' ? localStorage.getItem('sb_user') : null;
      const current = userJson ? JSON.parse(userJson) as User : null;
      if (!current) {
        return {
          success: false, data: null!,
          error: { code: 'UNAUTHORIZED', message: 'Not logged in', field: null },
          meta: { requestId: crypto.randomUUID(), timestamp: new Date().toISOString() },
        };
      }
      const updated: User = {
        ...current,
        fullName: payload.fullName,
        email: payload.email ?? current.email,
        updatedAt: new Date().toISOString(),
      };
      if (typeof window !== 'undefined') localStorage.setItem('sb_user', JSON.stringify(updated));
      return mockResponse(updated);
    }
    return fetchApi('/api/v1/users/me', {
      method: 'PUT',
      body: JSON.stringify(payload),
    });
  },
};
