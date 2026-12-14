const http = require("http");
const fs = require("fs");
const path = require("path");

const PORT = Number(process.env.PORT || 3000);
const LOG_DIR = path.join(__dirname, "logs");
const EVENTS_FILE = path.join(LOG_DIR, "events.jsonl");

fs.mkdirSync(LOG_DIR, { recursive: true });

function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = "";
    req.on("data", chunk => {
      data += chunk;
      if (data.length > 1024 * 1024) {
        reject(new Error("Body too large"));
        req.destroy();
      }
    });
    req.on("end", () => resolve(data));
    req.on("error", reject);
  });
}

function sendJson(res, code, payload) {
  const body = JSON.stringify(payload, null, 2);
  res.writeHead(code, {
    "Content-Type": "application/json; charset=utf-8",
    "Content-Length": Buffer.byteLength(body)
  });
  res.end(body);
}

function appendEvent(payload) {
  const row = {
    received_at: new Date().toISOString(),
    payload
  };
  fs.appendFileSync(EVENTS_FILE, `${JSON.stringify(row)}\n`, "utf8");
}

const server = http.createServer(async (req, res) => {
  if (req.method === "GET" && req.url === "/health") {
    sendJson(res, 200, { ok: true, service: "Easy Sync mock API" });
    return;
  }

  if (req.method === "POST" && req.url === "/easysync/webhook") {
    try {
      const raw = await readBody(req);
      const payload = raw ? JSON.parse(raw) : {};
      appendEvent(payload);
      console.log(`[${new Date().toISOString()}] received ${payload.direction || "UNKNOWN"} ${payload.amount || ""}`);
      sendJson(res, 200, {
        ok: true,
        message: "Easy Sync mock API received event",
        event_id: payload.event_id || null
      });
    } catch (error) {
      sendJson(res, 400, { ok: false, error: error.message });
    }
    return;
  }

  sendJson(res, 404, {
    ok: false,
    error: "Not found",
    endpoints: ["GET /health", "POST /easysync/webhook"]
  });
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`Easy Sync mock API listening on http://127.0.0.1:${PORT}`);
  console.log(`Webhook: http://127.0.0.1:${PORT}/easysync/webhook`);
  console.log(`Logs: ${EVENTS_FILE}`);
});
