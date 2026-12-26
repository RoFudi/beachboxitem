import type { Metadata } from "next";
import type { ReactNode } from "react";
import "./globals.css";

export const metadata: Metadata = {
  title: "BeachBoxItem - custom item stats, enchants, effects & skills for Minecraft",
  description:
    "Minecraft plugin (1.21.6 - 26.x) for Bukkit, Spigot, Paper, Purpur and Folia: MMOItems-style stats, enchantments, effects, actions and 30 animated skills.",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en">
      <body className="min-h-screen bg-slate-950 text-slate-100 antialiased">{children}</body>
    </html>
  );
}
