import { serveJar } from "@/lib/serveJar";

export const dynamic = "force-dynamic";

export async function GET() {
  return serveJar();
}
