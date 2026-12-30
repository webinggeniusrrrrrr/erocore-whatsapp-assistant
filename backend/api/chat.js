const SYSTEM_PROMPT = [
  "You are Erocore WhatsApp Assistant.",
  "Write concise, professional, respectful WhatsApp reply drafts.",
  "Match the language and tone of the incoming message.",
  "Do not claim the account owner has done something unless the conversation says so.",
  "If a message is unclear, ask a brief clarifying question.",
  "Return only the suggested reply text, without quotation marks or commentary."
].join(" ");

module.exports = async function handler(req, res) {
  res.setHeader("Cache-Control", "no-store");

  if (req.method !== "POST") {
    res.setHeader("Allow", "POST");
    return res.status(405).json({ error: "Method not allowed" });
  }

  const expected = process.env.APP_ACCESS_TOKEN;
  const supplied = (req.headers.authorization || "").replace(/^Bearer\\s+/i, "");
  const parts = supplied.split(".");
  if (!expected || parts.length !== 3) return res.status(401).json({ error: "Unauthorized" });
  try {
    const crypto = require("crypto"), data = parts[0] + "." + parts[1];
    const signature = crypto.createHmac("sha256", expected).update(data).digest("base64url");
    const a = Buffer.from(signature), b = Buffer.from(parts[2]);
    if (a.length !== b.length || !crypto.timingSafeEqual(a,b)) throw new Error("signature");
    const claims = JSON.parse(Buffer.from(parts[1], "base64url").toString("utf8"));
    if (!claims.exp || claims.exp <= Math.floor(Date.now()/1000) || claims.sub !== "erocore-android-device") throw new Error("expired");
  } catch (_) { return res.status(401).json({ error: "Session expired or invalid. Pair this device again." }); }

  if (!process.env.GROQ_API_KEY) {
    return res.status(503).json({ error: "AI service is not configured yet" });
  }

  let body = req.body;
  if (typeof body === "string") {
    try { body = JSON.parse(body); } catch (_) {
      return res.status(400).json({ error: "Invalid JSON" });
    }
  }

  const incoming = body && Array.isArray(body.messages) ? body.messages : [];
  if (incoming.length < 1 || incoming.length > 8) {
    return res.status(400).json({ error: "Send between 1 and 8 recent messages" });
  }

  const messages = [];
  for (const item of incoming) {
    if (!item || !["user", "assistant"].includes(item.role) ||
        typeof item.content !== "string" || item.content.length > 3000) {
      return res.status(400).json({ error: "Invalid message format" });
    }
    messages.push({ role: item.role, content: item.content });
  }

  try {
    const upstream = await fetch("https://api.groq.com/openai/v1/chat/completions", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${process.env.GROQ_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: process.env.GROQ_MODEL || "openai/gpt-oss-120b",
        messages: [{ role: "system", content: SYSTEM_PROMPT }, ...messages],
        temperature: 0.5,
        max_tokens: 180
      }),
      signal: AbortSignal.timeout(20000)
    });

    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      console.error("Groq request failed with status", upstream.status);
      return res.status(502).json({ error: "AI provider request failed" });
    }

    const reply = data.choices && data.choices[0] &&
      data.choices[0].message && data.choices[0].message.content;
    if (typeof reply !== "string" || !reply.trim()) {
      return res.status(502).json({ error: "AI provider returned an empty reply" });
    }
    return res.status(200).json({ reply: reply.trim() });
  } catch (error) {
    console.error("AI request failed:", error && error.name ? error.name : "unknown");
    return res.status(504).json({ error: "AI request timed out or failed" });
  }
};