"use client";

import { useEffect, useRef, useState } from "react";

const MIME = "data:application/java-archive;base64,";

/**
 * Loads the jar as a data URL (data:application/java-archive;base64,...), shows it in a selectable
 * field with a copy button and offers a download link that needs no server at all.
 */
export default function DataUrlCopy() {
  const [url, setUrl] = useState<string>("");
  const [state, setState] = useState<"loading" | "ready" | "error">("loading");
  const [copied, setCopied] = useState(false);
  const areaRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    let alive = true;
    (async () => {
      try {
        const res = await fetch("/data/jar-url");
        if (!res.ok) throw new Error(String(res.status));
        const text = (await res.text()).trim();
        if (!alive) return;
        setUrl(text);
        setState(text.startsWith(MIME) ? "ready" : "error");
      } catch {
        if (alive) setState("error");
      }
    })();
    return () => {
      alive = false;
    };
  }, []);

  async function copy() {
    try {
      await navigator.clipboard.writeText(url);
    } catch {
      const el = areaRef.current;
      if (el) {
        el.focus();
        el.select();
        try {
          document.execCommand("copy");
        } catch {
          // the user can still select the text manually
        }
      }
    }
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  function selectAll() {
    const el = areaRef.current;
    if (el) {
      el.focus();
      el.select();
    }
  }

  const chars = url.length > 0 ? url.length.toLocaleString("en-US") : "…";

  return (
    <div className="rounded-2xl border border-slate-700 bg-slate-900/70 p-5">
      <h2 className="text-lg font-bold text-white">data: link (copy &amp; download, no server needed)</h2>
      <p className="mt-1 text-sm text-slate-400">
        Self-contained data URL: <code className="text-emerald-300">{MIME}</code>
        {state === "ready" ? (
          <>
            {" "}— <b className="text-white">{chars}</b> characters ({(url.length / 1024 / 1024).toFixed(2)} MB of text)
          </>
        ) : null}
      </p>

      {state === "loading" && <p className="mt-4 text-sm text-slate-400">Generating data: link…</p>}
      {state === "error" && <p className="mt-4 text-sm text-red-400">Could not generate the data: link.</p>}

      {state === "ready" && (
        <>
          <textarea
            ref={areaRef}
            readOnly
            value={url}
            spellCheck={false}
            onFocus={(e) => e.currentTarget.select()}
            className="mt-4 h-36 w-full resize-y rounded-xl border border-slate-700 bg-black/50 p-3 font-mono text-[11px] leading-4 text-emerald-300 outline-none focus:border-cyan-400"
          />
          <div className="mt-3 flex flex-wrap gap-2">
            <button
              type="button"
              onClick={copy}
              className="rounded-lg bg-gradient-to-r from-sky-500 to-cyan-400 px-4 py-2 text-sm font-semibold text-slate-950 transition hover:brightness-110"
            >
              {copied ? "Copied ✓" : "Copy data: link"}
            </button>
            <button
              type="button"
              onClick={selectAll}
              className="rounded-lg border border-slate-600 px-4 py-2 text-sm font-medium text-slate-200 transition hover:border-cyan-300"
            >
              Select all
            </button>
            <a
              href={url}
              download="BeachBoxItem-1.0.0.jar"
              className="rounded-lg border border-emerald-500/50 bg-emerald-500/10 px-4 py-2 text-sm font-semibold text-emerald-300 transition hover:bg-emerald-500/20"
            >
              Download from this data: link
            </a>
          </div>
          <p className="mt-3 text-xs text-slate-500">
            The <code>data:</code> URL works offline: paste it into any tool, script or page and it decodes straight back to
            BeachBoxItem-1.0.0.jar.
          </p>
        </>
      )}
    </div>
  );
}
