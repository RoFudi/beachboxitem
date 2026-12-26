import { readFile } from "node:fs/promises";
import { join } from "node:path";

export const dynamic = "force-dynamic";

/**
 * Returns the compiled jar as a self-contained data URL:
 *   data:application/java-archive;base64,<base64>
 * Copy it anywhere (browser, script, tool) and download the jar without any server.
 */
export async function GET() {
  try {
    const bytes = await readFile(join(process.cwd(), "public", "downloads", "BeachBoxItem-1.0.0.jar"));
    return new Response("data:application/java-archive;base64," + bytes.toString("base64"), {
      status: 200,
      headers: {
        "Content-Type": "text/plain; charset=utf-8",
        "Cache-Control": "no-store",
      },
    });
  } catch {
    return new Response("BeachBoxItem jar not found - build it with: cd beachboxitem && mvn clean package", {
      status: 404,
      headers: { "Content-Type": "text/plain; charset=utf-8" },
    });
  }
}
