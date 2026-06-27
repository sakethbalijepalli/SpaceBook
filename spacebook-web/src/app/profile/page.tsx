'use client';

import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import AuthGuard from '@/components/layout/AuthGuard';
import Button from '@/components/ui/Button';
import Input from '@/components/ui/Input';
import { useProfile, useUpdateProfile } from '@/hooks/useProfile';

const profileSchema = z.object({
  fullName: z.string().min(2, 'Name must be at least 2 characters').max(100),
  email: z
    .string()
    .max(100)
    .refine(v => v === '' || z.string().email().safeParse(v).success, 'Invalid email address')
    .optional()
    .or(z.literal('')),
});
type ProfileFormValues = z.infer<typeof profileSchema>;

/**
 * Renders the profile settings page.
 *
 * Shows the current profile, allows updating the user's full name and email, and displays
 * form errors or a success message after saving.
 */
export default function ProfilePage() {
  const { profile, isLoading, isError } = useProfile();
  const updateProfile = useUpdateProfile();
  const [saved, setSaved] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<ProfileFormValues>({ resolver: zodResolver(profileSchema) });

  useEffect(() => {
    if (profile) {
      reset({ fullName: profile.fullName, email: profile.email ?? '' });
    }
  }, [profile, reset]);

  const onSubmit = async (values: ProfileFormValues) => {
    setSaved(false);
    const res = await updateProfile.mutateAsync({
      fullName: values.fullName,
      email: values.email || null,
    });
    if (res.success) {
      setSaved(true);
    } else {
      setError('root', { message: res.error?.message ?? 'Failed to update profile' });
    }
  };

  return (
    <AuthGuard>
      <Navbar />
      <main className="flex-1 bg-gray-50">
        <div className="max-w-xl mx-auto px-4 sm:px-6 py-10">
          <div className="mb-8">
            <p className="text-[10px] font-bold uppercase tracking-widest text-violet-600 mb-1">
              Account
            </p>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900">
              Your{' '}
              <span className="text-violet-600 underline decoration-2 underline-offset-4">
                profile
              </span>
            </h1>
          </div>

          <div className="bg-white border border-gray-200 rounded-sm p-6 sm:p-8">
            {isLoading ? (
              <div className="space-y-4">
                <div className="h-10 skeleton rounded-sm" />
                <div className="h-10 skeleton rounded-sm" />
                <div className="h-10 skeleton rounded-sm" />
              </div>
            ) : isError ? (
              <div className="text-center py-4">
                <h2 className="font-display text-lg font-bold text-gray-900">
                  Couldn’t load your profile
                </h2>
                <p className="text-sm text-gray-500 mt-2">
                  Something went wrong while fetching your details. Please try again.
                </p>
                <Button
                  variant="outline"
                  size="md"
                  className="mt-4"
                  onClick={() => window.location.reload()}
                >
                  Retry
                </Button>
              </div>
            ) : (
              <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate>
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Phone number
                  </label>
                  <p className="font-mono text-sm text-gray-900 bg-gray-50 border border-gray-200 rounded-sm px-3 py-2.5">
                    {profile?.phone ?? '—'}
                  </p>
                  <p className="text-xs text-gray-400 mt-1">
                    Phone number cannot be changed — it is your login credential.
                  </p>
                </div>

                <Input
                  label="Full name"
                  placeholder="Your full name"
                  error={errors.fullName?.message}
                  {...register('fullName')}
                />

                <Input
                  label="Email address"
                  type="email"
                  placeholder="you@example.com"
                  hint="Optional — used for booking receipts"
                  error={errors.email?.message}
                  {...register('email')}
                />

                {errors.root && (
                  <p className="text-sm text-red-600">{errors.root.message}</p>
                )}
                {saved && (
                  <p className="text-sm text-green-600">Profile updated successfully.</p>
                )}

                <div className="pt-2">
                  <Button
                    type="submit"
                    variant="primary"
                    size="md"
                    isLoading={isSubmitting || updateProfile.isPending}
                  >
                    Save changes
                  </Button>
                </div>
              </form>
            )}
          </div>
        </div>
      </main>
      <Footer />
    </AuthGuard>
  );
}
