import CopyLink from "@/components/CopyLink";
import DataUrlCopy from "@/components/DataUrlCopy";
import { CATEGORIES, SKILLS, STATS } from "@/data/plugin-data";

const PLATFORMS = ["Bukkit", "Spigot", "Paper", "Purpur", "Folia"];

const COMMANDS: { cmd: string; desc: string }[] = [
  { cmd: "/bi", desc: "Open the menu with every stat, effect, skill and enchantment (per weapon type). Icons are clickable." },
  { cmd: "/bi stat <stat> <value>", desc: "Add or set a custom stat on the held item. 0 removes it." },
  { cmd: "/bi enchant <enchantment> <level>", desc: "Tab-complete lists every vanilla enchantment. Any level up to 255." },
  { cmd: "/bi effect add <effect> <level>", desc: "Any vanilla potion effect, active while the item is held." },
  { cmd: "/bi skill add <skill> <level> [cooldown]", desc: "Adds a skill (Ten Rings is the strongest: 75 mana). Right-click to cast." },
  { cmd: "/mana add <player> <amount>", desc: "Permanently adds to the maximum mana of a player. Also /mana set and /mana info." },
  { cmd: "/manarepair [player]", desc: "Refills the mana pool." },
  { cmd: "/bi action set <trigger> <command>", desc: "Run commands on click, hit, swap-hand or consume (ItemTag style)." },
  { cmd: "/bi lore add|insert|set|remove|clear", desc: "Edit description lines, ItemEdit style." },
  { cmd: "/bi rename <name>", desc: "Supports &-codes, &#RRGGBB and gradients." },
  { cmd: "/bi hide <flag> | hideall", desc: "Hide tooltip details like ItemEdit." },
  { cmd: "/bi armor set <head|chest|legs|feet>", desc: "Make the held item wearable in an armor slot, even if it is not armor." },
  { cmd: "/bi unbreakable", desc: "Toggle unbreakable on the held item." },
];

const LORE_PREVIEW = [
  { t: "entry", bullet: "#C471F5", name: "ꜱʜᴀʀᴘɴᴇꜱꜱ", level: "7" },
  { t: "entry", bullet: "#C471F5", name: "ᴜɴʙʀᴇᴀᴋɪɴɢ", level: "3" },
  { t: "blank" },
  { t: "entry", bullet: "#43E97B", name: "ꜱᴘᴇᴇᴅ", level: "II" },
  { t: "blank" },
  { t: "text", color: "#55FFFF", text: "ᴀʙᴏᴠᴇ ᴛʜᴇ ꜱᴛᴀᴛꜱ" },
  { t: "blank" },
  { t: "stat", bullet: "#F6D365", name: "ᴀᴛᴛᴀᴄᴋ ᴅᴀᴍᴀɢᴇ", value: "+10" },
  { t: "stat", bullet: "#F6D365", name: "ᴄʀɪᴛɪᴄᴀʟ ꜱᴛʀɪᴋᴇ ᴄʜᴀɴᴄᴇ", value: "+25%" },
  { t: "blank" },
  { t: "stat", bullet: "#F6D365", name: "ꜰɪʀᴇ ᴅᴀᴍᴀɢᴇ", value: "+4" },
  { t: "stat", bullet: "#F6D365", name: "ɪᴄᴇ ᴅᴀᴍᴀɢᴇ", value: "+3" },
  { t: "blank" },
  { t: "text", color: "#FF5555", text: "ʙᴇʟᴏᴡ ᴛʜᴇ ꜱᴛᴀᴛꜱ" },
  { t: "blank" },
  { t: "entry", bullet: "#4FACFE", name: "ꜰɪʀᴇʙᴀʟʟ", level: "III" },
  { t: "muted", text: "   ᴄᴏᴏʟᴅᴏᴡɴ 6ꜱ · ᴍᴀɴᴀ 15" },
] as const;

function GradientText({ text, from, to }: { text: string; from: string; to: string }) {
  return (
    <span
      className="font-bold"
      style={{ backgroundImage: `linear-gradient(90deg, ${from}, ${to})`, WebkitBackgroundClip: "text", color: "transparent" }}
    >
      {text}
    </span>
  );
}

export default function HomePage() {
  return (
    <main className="mx-auto max-w-6xl px-6 py-12 text-slate-200">
      {/* Hero */}
      <section className="grid items-center gap-10 lg:grid-cols-2">
        <div>
          <p className="text-sm uppercase tracking-[0.2em] text-cyan-300/80">Minecraft plugin · Maven project</p>
          <h1 className="mt-3 text-5xl font-extrabold leading-tight sm:text-6xl">
            <GradientText text="BeachBoxItem" from="#4FACFE" to="#00F2FE" />
          </h1>
          <p className="mt-5 text-lg text-slate-300">
            Give any item MMOItems-style stats, vanilla enchantments, held potion effects, click actions and{" "}
            <b className="text-white">{SKILLS.length} animated skills</b> built with block displays, item displays, particles and sounds.
            Lore is generated automatically in small caps with RGB colors.
          </p>
          <div className="mt-6 flex flex-wrap gap-2">
            {PLATFORMS.map((p) => (
              <span key={p} className="rounded-full border border-cyan-400/30 bg-cyan-400/10 px-3 py-1 text-sm text-cyan-200">
                {p}
              </span>
            ))}
            <span className="rounded-full border border-emerald-400/30 bg-emerald-400/10 px-3 py-1 text-sm text-emerald-200">
              1.21.6 – 26.x
            </span>
            <span className="rounded-full border border-fuchsia-400/30 bg-fuchsia-400/10 px-3 py-1 text-sm text-fuchsia-200">Java 21+</span>
          </div>
          <div className="mt-8 flex flex-wrap gap-3">
            <a
              href="/data/jar"
              download
              className="rounded-xl bg-gradient-to-r from-sky-500 to-cyan-400 px-6 py-3 font-semibold text-slate-950 shadow-lg shadow-cyan-500/20 transition hover:brightness-110"
            >
              Download BeachBoxItem-1.0.0.jar
            </a>
            <a href="#build" className="rounded-xl border border-slate-600 px-6 py-3 font-semibold text-slate-200 transition hover:border-cyan-300">
              Build with Maven
            </a>
          </div>
          <CopyLink path="/data/jar" />
          <p className="mt-2 text-xs text-slate-500">
            Also served at <code className="text-slate-400">/application/data/jar</code> and{" "}
            <code className="text-slate-400">/downloads/BeachBoxItem-1.0.0.jar</code>
          </p>
          <dl className="mt-8 grid grid-cols-3 gap-4 text-center">
            {[
              [String(STATS.length), "custom stats"],
              [String(SKILLS.length), "skills"],
              ["∞", "enchant levels (≤255)"],
            ].map(([n, l]) => (
              <div key={l} className="rounded-xl border border-slate-700/70 bg-slate-900/60 p-4">
                <dt className="text-3xl font-bold text-white">{n}</dt>
                <dd className="text-xs uppercase tracking-wide text-slate-400">{l}</dd>
              </div>
            ))}
          </dl>
        </div>

        {/* Lore preview */}
        <div className="rounded-2xl border border-slate-700 bg-[#14081f] p-6 shadow-2xl shadow-fuchsia-900/20">
          <p className="mb-3 text-lg font-semibold text-amber-300">Excalibur</p>
          <div className="space-y-0.5 font-mono text-[15px] leading-6">
            <p className="text-emerald-300">ᴀ ʟᴇɢᴇɴᴅᴀʀʏ ʙʟᴀᴅᴇ</p>
            <p className="h-4" />
            {LORE_PREVIEW.map((l, i) => {
              if (l.t === "blank") return <p key={i} className="h-4" />;
              if (l.t === "text")
                return (
                  <p key={i} style={{ color: l.color }}>
                    {l.text}
                  </p>
                );
              if (l.t === "entry")
                return (
                  <p key={i} className="pl-1">
                    <span style={{ color: l.bullet }}>▸ </span>
                    <span className="text-[#E8E6F5]">{l.name} </span>
                    <span className="text-amber-300">{l.level}</span>
                  </p>
                );
              if (l.t === "stat")
                return (
                  <p key={i} className="pl-1">
                    <span style={{ color: l.bullet }}>▸ </span>
                    <span className="text-[#E8E6F5]">{l.name}</span>
                    <span className="text-slate-400">: </span>
                    <span className="text-emerald-300">{l.value}</span>
                  </p>
                );
              return (
                <p key={i} className="whitespace-pre pl-1 text-slate-400">
                  {l.text}
                </p>
              );
            })}
          </div>
          <p className="mt-4 text-xs text-slate-500">Order: description → enchantments → effects → stats → elements → skills. Section titles are hidden and every block is separated by a blank line.</p>
        </div>
      </section>

      {/* data: URL download */}
      <section className="mt-16">
        <DataUrlCopy />
      </section>

      {/* Commands */}
      <section className="mt-20">
        <h2 className="text-3xl font-bold text-white">Commands</h2>
        <p className="mt-2 text-slate-400">
          Main command <code className="text-cyan-300">/bi</code> (aliases <code className="text-cyan-300">/bbi</code>,{" "}
          <code className="text-cyan-300">/beachboxitem</code>) · permission <code className="text-cyan-300">beachboxitem.admin</code>
        </p>
        <div className="mt-6 grid gap-3 md:grid-cols-2">
          {COMMANDS.map((c) => (
            <div key={c.cmd} className="rounded-xl border border-slate-700/70 bg-slate-900/60 p-4">
              <code className="text-[15px] font-semibold text-cyan-300">{c.cmd}</code>
              <p className="mt-1 text-sm text-slate-400">{c.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Stats */}
      <section className="mt-20">
        <h2 className="text-3xl font-bold text-white">{STATS.length} custom stats</h2>
        <p className="mt-2 text-slate-400">
          Summed from the held item, the off hand and worn armor. Stats backed by a vanilla attribute (armor, max health, movement speed, attack damage...) use the raw vanilla value: armor 1 is +1 armor.
        </p>
        <div className="mt-6 space-y-3">
          {CATEGORIES.map((cat) => {
            const list = STATS.filter((s) => s.category === cat.key);
            return (
              <details key={cat.key} className="group rounded-xl border border-slate-700/70 bg-slate-900/60 p-4" open={cat.key === "OFFENSIVE"}>
                <summary className="flex cursor-pointer list-none items-center justify-between">
                  <span className="font-semibold text-white">
                    {cat.name} <span className="ml-2 text-sm font-normal text-slate-400">{list.length} stats · {cat.description}</span>
                  </span>
                  <span className="text-slate-500 transition group-open:rotate-90">▸</span>
                </summary>
                <div className="mt-4 grid gap-2 md:grid-cols-2">
                  {list.map((s) => (
                    <div key={s.id} className="rounded-lg bg-slate-800/60 px-3 py-2">
                      <p className="text-sm font-medium text-amber-200">
                        {s.name} <span className="ml-1 text-xs text-slate-500">{s.id}</span>
                      </p>
                      <p className="text-xs text-slate-400">{s.description}</p>
                    </div>
                  ))}
                </div>
              </details>
            );
          })}
        </div>
      </section>

      {/* Skills */}
      <section className="mt-20">
        <h2 className="text-3xl font-bold text-white">{SKILLS.length} animated skills</h2>
        <p className="mt-2 text-slate-400">
          Right-click with the item to cast. Every skill combines smooth block displays, item displays, particles and layered sounds. Cooldown and mana are configurable.
        </p>
        <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {SKILLS.map((s, i) => (
            <div key={s.id} className="rounded-xl border border-slate-700/70 bg-slate-900/60 p-4">
              <div className="flex items-center justify-between">
                <p className="font-semibold text-sky-300">
                  <span className="mr-2 text-slate-500">{String(i + 1).padStart(2, "0")}</span>
                  {s.name}
                </p>
                <span className="text-xs text-slate-500">
                  {s.cooldown}s · {s.mana} mana
                </span>
              </div>
              <p className="mt-1 text-sm text-slate-400">{s.description}</p>
              <code className="mt-2 block text-xs text-cyan-200/80">/bi skill add {s.id} 3</code>
            </div>
          ))}
        </div>
      </section>

      {/* Build */}
      <section id="build" className="mt-20 rounded-2xl border border-slate-700 bg-slate-900/70 p-8">
        <h2 className="text-3xl font-bold text-white">Build with Maven</h2>
        <p className="mt-2 text-slate-400">
          The plugin source lives in the <code className="text-cyan-300">beachboxitem/</code> folder of this project.
        </p>
        <pre className="mt-4 overflow-x-auto rounded-xl bg-black/50 p-4 text-sm text-emerald-300">
{`cd beachboxitem
mvn clean package
# → target/BeachBoxItem-1.0.0.jar   (copy it to your server's /plugins folder)`}
        </pre>
        <p className="mt-4 text-sm text-slate-400">
          Compiled against the 1.21.6 API with Java 21 and only stable Bukkit API, so the same jar runs on every version up to 26.x. Folia is detected
          automatically (<code className="text-cyan-300">folia-supported: true</code>). Everything is configurable in{" "}
          <code className="text-cyan-300">plugins/BeachBoxItem/config.yml</code>.
        </p>
      </section>

      <footer className="mt-16 text-center text-sm text-slate-500">BeachBoxItem · English only · Bukkit / Spigot / Paper / Purpur / Folia</footer>
    </main>
  );
}
