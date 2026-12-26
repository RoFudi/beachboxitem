"use client";

import { useState } from "react";

/** Shows the absolute download link and copies it to the clipboard. */
export default function CopyLink({ path }: { path: string }) {
  const [copied, setCopied] = useState(false);

  async function copy() {
    const url = typeof window === "undefined" ? path : window.location.origin + path;
    try {
      await navigator.clipboard.writeText(url);
    } catch {
      const el = document.createElement("textarea");
      el.value = url;
      document.body.appendChild(el);
      el.select();
      document.execCommand("copy");
      el.remove();
    }
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  }

  return (
    <div className="mt-4 flex flex-wrap items-center gap-2 rounded-xl border border-slate-700 bg-black/40 p-2">
      <code className="min-w-0 flex-1 truncate px-2 text-sm text-emerald-300">{path}</code>
      <button
        type="button"
        onClick={copy}
        className="rounded-lg border border-slate-600 px-3 py-1.5 text-sm font-medium text-slate-200 transition hover:border-cyan-300 hover:text-cyan-200"
      >
        {copied ? "Copied ✓" : "Copy http link"}
      </button>
      <a
        href={path}
        download
        className="rounded-lg bg-cyan-400/90 px-3 py-1.5 text-sm font-semibold text-slate-950 transition hover:bg-cyan-300"
      >
        Download
      </a>
    </div>
  );
}
