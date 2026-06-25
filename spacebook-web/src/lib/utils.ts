/* ============================================================
   SpaceBook India — Shared Utilities
   ============================================================ */

/**
 * Format paise (integer) to INR display string.
 * e.g. 150000 → "₹1,500"
 * Always use this — never divide by 100 inline.
 */
export function formatINR(paise: number): string {
  const rupees = paise / 100;
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 0,
  }).format(rupees);
}

/**
 * Convert whole rupees to paise (the integer unit stored everywhere).
 * e.g. 1500 → 150000. Use at the form→API boundary.
 */
export function rupeesToPaise(rupees: number): number {
  return Math.round(rupees * 100);
}

/**
 * Convert paise back to whole rupees for editable numeric inputs.
 * e.g. 150000 → 1500. For display use formatINR instead.
 */
export function paiseToRupees(paise: number): number {
  return Math.round(paise / 100);
}

/**
 * Format paise to INR with decimals.
 * e.g. 150050 → "₹1,500.50"
 */
export function formatINRDecimal(paise: number): string {
  const rupees = paise / 100;
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(rupees);
}

/**
 * Format a time slot for display.
 * e.g. "14:00" → "2:00 PM"
 */
export function formatSlot(time: string): string {
  const [hours, minutes] = time.split(':').map(Number);
  const period = hours >= 12 ? 'PM' : 'AM';
  const displayHours = hours % 12 || 12;
  return `${displayHours}:${minutes.toString().padStart(2, '0')} ${period}`;
}

/**
 * Format an ISO date string to a readable date.
 * e.g. "2026-06-15T14:00:00Z" → "Jun 15, 2026"
 */
export function formatDate(isoString: string): string {
  return new Date(isoString).toLocaleDateString('en-IN', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
}

/**
 * Format an ISO date string to date + time.
 * e.g. "2026-06-15T14:00:00Z" → "Jun 15, 2026 · 2:00 PM"
 */
export function formatDateTime(isoString: string): string {
  const date = new Date(isoString);
  const dateStr = date.toLocaleDateString('en-IN', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  });
  const timeStr = date.toLocaleTimeString('en-IN', {
    hour: 'numeric',
    minute: '2-digit',
    hour12: true,
  });
  return `${dateStr} · ${timeStr}`;
}

/**
 * Format a duration in hours.
 * e.g. 2.5 → "2.5 hrs", 1 → "1 hr"
 */
export function formatDuration(hours: number): string {
  return `${hours} ${hours === 1 ? 'hr' : 'hrs'}`;
}

/**
 * Normalize phone number to E.164 format (+91...).
 */
export function normalizePhone(phone: string): string {
  const digits = phone.replace(/\D/g, '');
  if (digits.startsWith('91') && digits.length === 12) {
    return `+${digits}`;
  }
  if (digits.length === 10) {
    return `+91${digits}`;
  }
  return `+${digits}`;
}

/**
 * Mask a phone number for display in logs/UI.
 * e.g. "+919876543210" → "+91-XXXXX-X3210"
 */
export function maskPhone(phone: string): string {
  if (phone.length < 10) return phone;
  const last4 = phone.slice(-4);
  return `+91-XXXXX-X${last4.slice(1)}`;
}

/**
 * Generate a CSS class string from conditionally included classes.
 */
export function cn(...classes: (string | false | null | undefined)[]): string {
  return classes.filter(Boolean).join(' ');
}

/**
 * Truncate text with ellipsis.
 */
export function truncate(text: string, maxLength: number): string {
  if (text.length <= maxLength) return text;
  return text.slice(0, maxLength - 1) + '…';
}

/**
 * Get day-of-week name from number.
 * 0 = Sunday, 6 = Saturday
 */
export function getDayName(day: number): string {
  const days = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  return days[day] ?? 'Unknown';
}

/**
 * Get short day-of-week name from number.
 */
export function getDayShort(day: number): string {
  const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  return days[day] ?? '??';
}

/**
 * Category display emoji map.
 */
export function getCategoryEmoji(category: string): string {
  const map: Record<string, string> = {
    dance_studio: '💃',
    music_rehearsal: '🎵',
    photography: '📸',
    podcast: '🎙️',
    event_hall: '🎪',
  };
  return map[category] ?? '🏢';
}
