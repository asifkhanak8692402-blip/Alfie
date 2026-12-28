import express from "express";
import OpenAI from "openai";
import path from "node:path";
import { fileURLToPath } from "node:url";

const app = express();
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PORT = Number(process.env.PORT || 3000);
const MODEL = process.env.OPENAI_MODEL || "gpt-6-luna";
function getOpenAIClient() {
  return new OpenAI({ apiKey: process.env.OPENAI_API_KEY });
}

app.disable("x-powered-by");
app.use(express.json({ limit: "32kb" }));

// Optional private access gate. Set ALFIE_ACCESS_CODE in Render for a private app.
app.use("/api", (req, res, next) => {
  const expected = process.env.ALFIE_ACCESS_CODE;
  if (expected && req.header("x-alfie-access-code") !== expected) {
    return res.status(401).json({ error: "Access code required. Open Settings and enter your ALFIE access code." });
  }
  next();
});

app.get("/api/health", (_req, res) => {
  res.json({ ok: true, name: "ALFIE", model: MODEL, apiKeyConfigured: Boolean(process.env.OPENAI_API_KEY) });
});

app.post("/api/chat", async (req, res) => {
  try {
    if (!process.env.OPENAI_API_KEY) {
      return res.status(503).json({ error: "ALFIE is not connected yet. Add OPENAI_API_KEY in your hosting environment settings." });
    }

    const message = typeof req.body?.message === "string" ? req.body.message.trim() : "";
    if (!message || message.length > 12000) {
      return res.status(400).json({ error: "Please send a message (maximum 12,000 characters)." });
    }

    let conversation = typeof req.body?.conversationId === "string" ? req.body.conversationId : "";
    if (!conversation || !/^conv_[A-Za-z0-9_-]+$/.test(conversation)) {
      const client = getOpenAIClient();
      const created = await client.conversations.create({});
      conversation = created.id;
    }

    const client = getOpenAIClient();
    const response = await client.responses.create({
      model: MODEL,
      conversation,
      instructions: "You are ALFIE, a helpful, warm, practical personal AI assistant. Be honest about your abilities. Never claim you performed actions you did not perform. Keep answers clear and mobile-friendly. Do not ask users to reveal passwords, API keys, or private credentials.",
      input: [{ role: "user", content: message }],
      max_output_tokens: 1200
    });

    res.json({ reply: response.output_text || "I couldn't generate a text response. Please try again.", conversationId: conversation });
  } catch (error) {
    console.error("ALFIE request failed:", error?.message || error);
    const status = Number(error?.status) >= 400 && Number(error?.status) < 500 ? 400 : 500;
    res.status(status).json({ error: status === 400 ? (error?.message || "The request could not be completed.") : "ALFIE had a temporary problem. Check your API billing/key and try again." });
  }
});

app.use(express.static(path.join(__dirname, "public")));
app.use((_req, res) => res.sendFile(path.join(__dirname, "public", "index.html")));

app.listen(PORT, "0.0.0.0", () => console.log(`ALFIE listening on port ${PORT}`));
