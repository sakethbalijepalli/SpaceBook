import type { Metadata } from "next";
import { Inter, Space_Grotesk, Fira_Code } from "next/font/google";
import "./globals.css";
import Providers from "./Providers";

const inter = Inter({
  variable: "--font-sans",
  subsets: ["latin"],
  weight: ["300", "400", "500", "600", "700"],
});

const spaceGrotesk = Space_Grotesk({
  variable: "--font-display",
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
});

const firaCode = Fira_Code({
  variable: "--font-mono",
  subsets: ["latin"],
  weight: ["400", "500"],
});

export const metadata: Metadata = {
  title: "SpaceBook India — Hourly Creative Studios on Demand",
  description:
    "Book professional dance studios, music rehearsal rooms, photography studios, podcast studios, and event halls by the hour across Hyderabad, Bangalore, Mumbai, and Delhi NCR.",
  keywords: [
    "studio rental",
    "dance studio",
    "music rehearsal",
    "photography studio",
    "podcast studio",
    "event hall",
    "hourly rental",
    "India",
    "Hyderabad",
    "Bangalore",
    "Mumbai",
    "Delhi",
  ],
  openGraph: {
    title: "SpaceBook India — Hourly Creative Studios on Demand",
    description:
      "Book professional studios by the hour. Dance, music, photography, podcast, and event spaces across India.",
    type: "website",
    locale: "en_IN",
    siteName: "SpaceBook India",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${inter.variable} ${spaceGrotesk.variable} ${firaCode.variable} h-full`}
    >
      <body className="min-h-full flex flex-col font-sans antialiased bg-gray-50 text-gray-900">
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
