'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import Navbar from '@/components/layout/Navbar';
import Footer from '@/components/layout/Footer';
import Button from '@/components/ui/Button';
import { useAuthStore } from '@/lib/auth';
import { normalizePhone } from '@/lib/utils';
import { ChevronLeft, Phone, Shield } from 'lucide-react';

type Step = 'phone' | 'otp';

/**
 * Renders the phone-number login page with OTP verification.
 */
export default function LoginPage() {
  const router = useRouter();
  const { sendOtp, login, isLoading } = useAuthStore();
  const [step, setStep] = useState<Step>('phone');
  const [phone, setPhone] = useState('');
  const [otp, setOtp] = useState('');
  const [error, setError] = useState('');

  const handleSendOtp = async () => {
    setError('');
    if (phone.replace(/\D/g, '').length < 10) {
      setError('Please enter a valid 10-digit phone number');
      return;
    }
    const normalized = normalizePhone(phone);
    const result = await sendOtp(normalized);
    if (result.ok) {
      setStep('otp');
    } else {
      const messages: Record<string, string> = {
        'auth/too-many-requests':    'Too many attempts. Please try again later.',
        'auth/invalid-phone-number': 'Invalid phone number format.',
        'auth/captcha-check-failed': 'reCAPTCHA check failed. Please retry.',
      };
      setError(messages[result.errorCode ?? ''] ?? 'Failed to send OTP. Please try again.');
    }
  };

  const handleVerifyOtp = async () => {
    setError('');
    if (otp.length !== 6) {
      setError('Please enter the 6-digit OTP');
      return;
    }
    const result = await login(otp);
    if (result.ok) {
      router.push('/');
    } else {
      const messages: Record<string, string> = {
        'auth/invalid-verification-code': 'Incorrect OTP. Please check and retry.',
        'auth/code-expired':              'OTP has expired. Please request a new one.',
        'auth/session-expired':           'Session expired. Please request a new OTP.',
      };
      setError(messages[result.errorCode ?? ''] ?? 'Invalid OTP. Please try again.');
    }
  };

  return (
    <>
      <Navbar />

      <main className="flex-1 bg-gray-50 flex items-center justify-center px-4 py-16">
        <div className="w-full max-w-sm">
          {/* Brand */}
          <div className="text-center mb-8">
            <div className="w-12 h-12 bg-violet-600 rounded-sm flex items-center justify-center text-white font-bold font-display text-2xl mx-auto mb-4">
              S
            </div>
            <h1 className="font-display text-2xl font-bold tracking-tight text-gray-900">
              Welcome to SpaceBook
              <span className="text-violet-600 font-sans underline decoration-2 underline-offset-4 font-bold ml-1">
                India
              </span>
            </h1>
            <p className="text-sm text-gray-500 mt-2">
              Log in or sign up with your phone number
            </p>
          </div>

          {/* Card */}
          <div className="bg-white border border-gray-200 rounded-sm p-6">
            {step === 'phone' ? (
              <div className="space-y-4">
                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-1.5">
                    Phone Number
                  </label>
                  <div className="flex items-stretch">
                    <span className="inline-flex items-center px-3 border border-r-0 border-gray-300 bg-gray-50 text-sm text-gray-500 font-mono rounded-sm rounded-r-none">
                      +91
                    </span>
                    <input
                      type="tel"
                      value={phone}
                      onChange={(e) => {
                        const digits = e.target.value.replace(/\D/g, '').slice(0, 10);
                        setPhone(digits);
                        setError('');
                      }}
                      placeholder="98765 43210"
                      className="flex-1 border border-gray-300 rounded-sm rounded-l-none px-3 py-2.5 text-gray-900 font-mono text-sm focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500"
                      autoFocus
                    />
                  </div>
                  {error && <p className="mt-1 text-xs text-red-600">{error}</p>}
                </div>

                <Button
                  variant="primary"
                  size="lg"
                  className="w-full"
                  onClick={handleSendOtp}
                  isLoading={isLoading}
                >
                  <Phone className="w-4 h-4 mr-2" />
                  Send OTP
                </Button>

                <div className="flex items-center space-x-2 text-xs text-gray-400 justify-center">
                  <Shield className="w-3.5 h-3.5" />
                  <span>OTP sent via SMS by Firebase</span>
                </div>
              </div>
            ) : (
              <div className="space-y-4">
                <button
                  className="flex items-center text-sm text-gray-500 hover:text-violet-600 transition-colors"
                  onClick={() => { setStep('phone'); setOtp(''); setError(''); }}
                >
                  <ChevronLeft className="w-4 h-4 mr-1" />
                  Change number
                </button>

                <div>
                  <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-1.5">
                    Enter OTP
                  </label>
                  <p className="text-xs text-gray-500 mb-2">
                    Sent to <span className="font-mono font-medium text-gray-900">+91 {phone}</span>
                  </p>
                  <input
                    type="text"
                    value={otp}
                    onChange={(e) => {
                      const digits = e.target.value.replace(/\D/g, '').slice(0, 6);
                      setOtp(digits);
                      setError('');
                    }}
                    placeholder="000000"
                    maxLength={6}
                    className="w-full border border-gray-300 rounded-sm px-3 py-3 text-center text-xl font-mono tracking-[0.5em] text-gray-900 focus:outline-none focus:border-violet-500 focus:ring-1 focus:ring-violet-500"
                    autoFocus
                  />
                  {error && <p className="mt-1 text-xs text-red-600">{error}</p>}
                </div>

                <Button
                  variant="primary"
                  size="lg"
                  className="w-full"
                  onClick={handleVerifyOtp}
                  isLoading={isLoading}
                >
                  Verify & Log In
                </Button>

                <button
                  className="w-full text-center text-xs text-violet-600 hover:text-violet-700 font-medium"
                  onClick={handleSendOtp}
                >
                  Resend OTP
                </button>
              </div>
            )}
          </div>

          {/* Terms */}
          <p className="text-xs text-gray-400 text-center mt-4 leading-relaxed">
            By continuing, you agree to our{' '}
            <Link href="/terms" className="text-violet-600 hover:underline">Terms</Link>
            {' '}and{' '}
            <Link href="/privacy" className="text-violet-600 hover:underline">Privacy Policy</Link>.
          </p>
        </div>
      </main>

      <Footer />

      {/* Invisible reCAPTCHA anchor required by Firebase phone auth SDK */}
      <div id="recaptcha-container" />
    </>
  );
}
