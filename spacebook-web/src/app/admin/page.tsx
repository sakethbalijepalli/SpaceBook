'use client';

import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import PendingSpaceRow from '@/components/admin/PendingSpaceRow';
import { usePendingSpaces, useApproveSpace, useAuditLog } from '@/hooks/useAdmin';
import { ShieldCheck, ClipboardList } from 'lucide-react';

/**
 * Renders the admin moderation dashboard: a queue of listings awaiting approval and a
 * compact audit log of recent admin actions.
 *
 * @returns The admin dashboard layout.
 */
export default function AdminDashboard() {
  const { data: pendingData, isLoading: pendingLoading } = usePendingSpaces();
  const { data: auditData, isLoading: auditLoading } = useAuditLog();
  const approve = useApproveSpace();

  const pending = pendingData?.items ?? [];
  const auditEntries = auditData?.items ?? [];

  return (
    <AuthGuard role="admin">
      <Navbar />
      <main className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-12">
        <header>
          <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600">Admin</p>
          <h1 className="font-display text-3xl font-bold text-gray-900">Moderation</h1>
        </header>

        {/* Pending approvals */}
        <section className="space-y-4">
          <div className="flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-violet-600" />
            <h2 className="font-display text-xl font-bold text-gray-900">
              Pending Approval
              <span className="ml-2 text-sm font-mono text-gray-400">({pending.length})</span>
            </h2>
          </div>

          {pendingLoading ? (
            <p className="text-sm text-gray-500">Loading pending listings…</p>
          ) : pending.length === 0 ? (
            <p className="text-sm text-gray-500">No listings awaiting approval.</p>
          ) : (
            <div className="space-y-3">
              {pending.map(space => (
                <PendingSpaceRow
                  key={space.id}
                  space={space}
                  onApprove={(id) => approve.mutate(id)}
                  isApproving={approve.isPending && approve.variables === space.id}
                />
              ))}
            </div>
          )}

          {approve.isError && (
            <p className="text-sm text-red-600">
              {approve.error instanceof Error ? approve.error.message : 'Approval failed.'}
            </p>
          )}
        </section>

        {/* Audit log */}
        <section className="space-y-4">
          <div className="flex items-center gap-2">
            <ClipboardList className="w-5 h-5 text-violet-600" />
            <h2 className="font-display text-xl font-bold text-gray-900">Audit Log</h2>
          </div>

          {auditLoading ? (
            <p className="text-sm text-gray-500">Loading audit log…</p>
          ) : auditEntries.length === 0 ? (
            <p className="text-sm text-gray-500">No admin actions recorded yet.</p>
          ) : (
            <ul className="divide-y divide-gray-100 border border-gray-200 rounded-sm">
              {auditEntries.map(entry => (
                <li key={entry.id} className="flex items-center justify-between gap-4 px-4 py-3 text-sm">
                  <span className="text-gray-900">
                    <span className="font-mono text-xs text-violet-600">{entry.action}</span>
                    {' · '}
                    {entry.entityType}
                  </span>
                  <span className="text-gray-500 shrink-0">
                    {entry.actorName ?? 'Unknown'} · {new Date(entry.createdAt).toLocaleString()}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </main>
      <Footer />
    </AuthGuard>
  );
}
