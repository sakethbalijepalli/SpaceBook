'use client';

import { cn } from '@/lib/utils';
import type { BookingStatus } from '@/types';
import { BOOKING_STATUS_LABELS } from '@/types';

interface BadgeProps {
  status: BookingStatus;
  className?: string;
}

const statusStyles: Record<BookingStatus, string> = {
  confirmed: 'bg-green-50 text-green-700 border-green-200',
  pending: 'bg-amber-50 text-amber-700 border-amber-200',
  cancelled_guest: 'bg-red-50 text-red-700 border-red-200',
  cancelled_host: 'bg-red-50 text-red-700 border-red-200',
  cancelled_admin: 'bg-red-50 text-red-700 border-red-200',
  completed: 'bg-blue-50 text-blue-700 border-blue-200',
  refunded: 'bg-gray-50 text-gray-700 border-gray-200',
};

export default function Badge({ status, className }: BadgeProps) {
  return (
    <span
      className={cn(
        'font-mono text-[11px] font-medium px-2 py-0.5 rounded-sm border inline-block',
        statusStyles[status],
        className
      )}
    >
      {BOOKING_STATUS_LABELS[status]}
    </span>
  );
}
