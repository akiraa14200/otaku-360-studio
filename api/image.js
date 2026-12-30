module.exports = async (req, res) => {
  const raw = req.query && req.query.url;
  if (!raw || typeof raw !== "string") return res.status(400).send("Missing image URL");
  let target;
  try { target = new URL(raw); } catch { return res.status(400).send("Invalid image URL"); }
  const allowed = new Set(["m.imageimg.net", "aonohako-anime.com", "ruridra-anime.jp", "img.youtube.com"]);
  if (target.protocol !== "https:" || !allowed.has(target.hostname)) return res.status(403).send("Image host not allowed");
  try {
    const upstream = await fetch(target.toString(), { headers: { "User-Agent": "OTAKU360-Image-Preview/1.0" } });
    if (!upstream.ok) return res.status(upstream.status).send("Image source unavailable");
    const type = upstream.headers.get("content-type") || "";
    if (!type.startsWith("image/")) return res.status(415).send("Source did not return an image");
    const bytes = Buffer.from(await upstream.arrayBuffer());
    res.setHeader("Content-Type", type);
    res.setHeader("Cache-Control", "public, s-maxage=86400, stale-while-revalidate=604800");
    res.setHeader("X-Content-Type-Options", "nosniff");
    return res.status(200).send(bytes);
  } catch { return res.status(502).send("Could not retrieve image"); }
};