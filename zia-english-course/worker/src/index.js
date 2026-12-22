// Zia AI proxy: Android app -> (Cloudflare Worker, menyimpan GEMINI_API_KEY) -> Gemini API.
// Key Gemini hanya ada di Worker (secret), tidak pernah ada di APK.

const MAX_BODY = 16 * 1024;
const MAX_MESSAGES = 20;
const MAX_CONTENT = 800;
const MAX_SYSTEM = 2500;

const json = (data, status = 200) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" },
  });

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/") return new Response("Zia AI proxy OK");
    if (request.method !== "POST" || url.pathname !== "/chat") return json({ error: "not_found" }, 404);

    if (!env.GEMINI_API_KEY) return json({ error: "not_configured" }, 503);

    // --- batasan laju (per perangkat, per IP, dan global per lokasi) untuk menjaga kuota gratis ---
    const device = (request.headers.get("x-device-id") || "").slice(0, 64);
    const ip = request.headers.get("cf-connecting-ip") || "unknown";
    if (!/^[A-Za-z0-9-]{8,64}$/.test(device)) return json({ error: "bad_device" }, 400);
    const checks = await Promise.all([
      env.DEVICE_LIMITER.limit({ key: `d:${device}` }),
      env.IP_LIMITER.limit({ key: `ip:${ip}` }),
      env.GLOBAL_LIMITER.limit({ key: "global" }),
    ]);
    if (checks.some((c) => !c.success)) return json({ error: "rate_limited" }, 429);

    // --- validasi input ---
    const raw = await request.text();
    if (raw.length > MAX_BODY) return json({ error: "too_large" }, 413);
    let body;
    try {
      body = JSON.parse(raw);
    } catch {
      return json({ error: "bad_json" }, 400);
    }
    const system = typeof body.system === "string" ? body.system.slice(0, MAX_SYSTEM) : "";
    const msgs = Array.isArray(body.messages) ? body.messages.slice(-MAX_MESSAGES) : [];
    const contents = [];
    for (const m of msgs) {
      if (!m || (m.role !== "user" && m.role !== "assistant") || typeof m.content !== "string") continue;
      const role = m.role === "user" ? "user" : "model";
      const text = m.content.slice(0, MAX_CONTENT);
      const last = contents[contents.length - 1];
      if (last && last.role === role) last.parts[0].text += "\n" + text;
      else contents.push({ role, parts: [{ text }] });
    }
    while (contents.length && contents[0].role !== "user") contents.shift();
    if (!contents.length) return json({ error: "no_messages" }, 400);

    // --- panggil Gemini (model utama, lalu cadangan bila sibuk/timeout) ---
    const models = [env.GEMINI_MODEL || "gemini-flash-latest", env.GEMINI_FALLBACK].filter(Boolean);
    const payload = JSON.stringify({
      systemInstruction: system ? { parts: [{ text: system }] } : undefined,
      contents,
      generationConfig: { maxOutputTokens: 800, temperature: 0.7 },
    });
    let upstream = null;
    let lastError = { error: "upstream_timeout" };
    let status = 502;
    for (const model of models) {
      try {
        const r = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
          {
            method: "POST",
            headers: { "content-type": "application/json", "x-goog-api-key": env.GEMINI_API_KEY },
            body: payload,
            signal: AbortSignal.timeout(20000),
          },
        );
        if (r.ok) {
          upstream = r;
          break;
        }
        status = r.status === 429 ? 429 : 502;
        lastError = { error: r.status === 429 ? "quota" : "upstream", status: r.status, model };
      } catch (e) {
        status = 504;
        lastError = { error: "upstream_timeout", model };
      }
    }
    if (!upstream) return json(lastError, status);

    const data = await upstream.json();
    const parts = data?.candidates?.[0]?.content?.parts ?? [];
    const reply = parts.map((p) => p.text ?? "").join("").trim();
    return json({ reply: reply || "Sorry, can you say that again?" });
  },
};
