const dns = require("node:dns").promises;
const net = require("node:net");

const MAX_BYTES = 12 * 1024 * 1024;
const TIMEOUT_MS = 12000;
const REDIRECTS = new Set([301, 302, 303, 307, 308]);

function isPrivateIpv4(ip) {
  const p = ip.split(".").map(Number);
  if (p.length !== 4 || p.some(n => !Number.isInteger(n) || n < 0 || n > 255)) return true;
  return p[0] === 0 || p[0] === 10 || p[0] === 127 ||
    (p[0] === 169 && p[1] === 254) ||
    (p[0] === 172 && p[1] >= 16 && p[1] <= 31) ||
    (p[0] === 192 && p[1] === 168) ||
    (p[0] === 100 && p[1] >= 64 && p[1] <= 127) ||
    (p[0] >= 224);
}

function isPrivateIpv6(ip) {
  const value = ip.toLowerCase().split("%")[0];
  if (value === "::" || value === "::1" || value.startsWith("fc") ||
      value.startsWith("fd") || value.startsWith("fe8") ||
      value.startsWith("fe9") || value.startsWith("fea") ||
      value.startsWith("feb") || value.startsWith("ff")) return true;
  const mapped = value.match(/::ffff:(\d+\.\d+\.\d+\.\d+)$/);
  return mapped ? isPrivateIpv4(mapped[1]) : false;
}

async function assertPublicTarget(value) {
  let target;
  try { target = new URL(value); } catch { throw new Error("Invalid image URL"); }
  if (!["http:", "https:"].includes(target.protocol) || target.username || target.password) {
    throw new Error("Only public HTTP(S) image URLs are supported");
  }
  const host = target.hostname.toLowerCase().replace(/\.$/, "");
  if (!host || host === "localhost" || host.endsWith(".localhost") ||
      host.endsWith(".local") || host.endsWith(".internal")) {
    throw new Error("Private hosts are not allowed");
  }
  const version = net.isIP(host);
  if (version === 4 && isPrivateIpv4(host)) throw new Error("Private IPs are not allowed");
  if (version === 6 && isPrivateIpv6(host)) throw new Error("Private IPs are not allowed");
  if (!version) {
    const records = await dns.lookup(host, { all: true, verbatim: true });
    if (!records.length || records.some(r => net.isIP(r.address) === 4
        ? isPrivateIpv4(r.address)
        : isPrivateIpv6(r.address))) {
      throw new Error("Image host does not resolve to public addresses");
    }
  }
  return target;
}

async function readLimited(response) {
  const declared = Number(response.headers.get("content-length") || 0);
  if (declared > MAX_BYTES) throw new Error("Image is too large");
  if (!response.body) throw new Error("Empty image response");
  const reader = response.body.getReader();
  const chunks = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > MAX_BYTES) {
      await reader.cancel();
      throw new Error("Image is too large");
    }
    chunks.push(Buffer.from(value));
  }
  return Buffer.concat(chunks, total);
}

module.exports = async (req, res) => {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Accept");
  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "GET") return res.status(405).json({ error: "Method not allowed" });

  const raw = req.query && req.query.url;
  if (typeof raw !== "string" || !raw.trim() || raw.length > 4096) {
    return res.status(400).json({ error: "A valid image URL is required" });
  }

  try {
    let target = await assertPublicTarget(raw.trim());
    let upstream;
    for (let hop = 0; hop <= 4; hop++) {
      upstream = await fetch(target.toString(), {
        redirect: "manual",
        signal: AbortSignal.timeout(TIMEOUT_MS),
        headers: {
          "Accept": "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8",
          "User-Agent": "Mozilla/5.0 (compatible; OtakuPageStudio/2.0)"
        }
      });
      if (!REDIRECTS.has(upstream.status)) break;
      const location = upstream.headers.get("location");
      if (!location || hop === 4) throw new Error("Too many or invalid image redirects");
      target = await assertPublicTarget(new URL(location, target).toString());
    }

    if (!upstream || !upstream.ok) {
      return res.status(502).json({ error: "Image source rejected the request" });
    }
    const contentType = (upstream.headers.get("content-type") || "").split(";")[0].trim().toLowerCase();
    if (!contentType.startsWith("image/") || contentType === "image/svg+xml") {
      return res.status(415).json({ error: "The URL did not return a supported raster image" });
    }

    const bytes = await readLimited(upstream);
    res.setHeader("Content-Type", contentType);
    res.setHeader("Content-Length", String(bytes.length));
    res.setHeader("Cache-Control", "public, s-maxage=86400, stale-while-revalidate=604800");
    res.setHeader("X-Content-Type-Options", "nosniff");
    return res.status(200).send(bytes);
  } catch (error) {
    const message = error && error.message ? error.message : "Image retrieval failed";
    const status = /private|public addresses|invalid image url|only public/i.test(message) ? 403 :
      /too large/i.test(message) ? 413 : 502;
    return res.status(status).json({ error: message });
  }
};
