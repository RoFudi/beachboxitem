import { readFile } from "node:fs/promises";
import { join } from "node:path";

/** Serves the compiled BeachBoxItem jar as a download (Content-Type: application/java-archive). */
export async function serveJar(): Promise<Response> {
  const file = join(process.cwd(), "public", "downloads", "BeachBoxItem-1.0.0.jar");

  let bytes: Buffer;
  try {
    bytes = await readFile(file);
  } catch {
    return new Response("BeachBoxItem jar not found. Build it with: cd beachboxitem && mvn clean package", {
      status: 404,
      headers: { "Content-Type": "text/plain; charset=utf-8" },
    });
  }

  return new Response(new Uint8Array(bytes), {
    status: 200,
    headers: {
      "Content-Type": "application/java-archive",
      "Content-Disposition": 'attachment; filename="BeachBoxItem-1.0.0.jar"',
      "Content-Length": String(bytes.length),
      "Cache-Control": "no-store",
    },
  });
}
