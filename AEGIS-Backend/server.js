const http = require("http");
const os = require("os");

const PORT = 3001;
const alerts = new Map();
const journeys = new Map();

function readBody(req) {
  return new Promise((resolve) => {
    let data = "";
    req.on("data", (chunk) => (data += chunk));
    req.on("end", () => {
      try {
        resolve(data ? JSON.parse(data) : {});
      } catch {
        resolve({});
      }
    });
  });
}

function sendJson(res, status, obj) {
  res.writeHead(status, {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type"
  });
  res.end(JSON.stringify(obj));
}

function getLanIps() {
  const nets = os.networkInterfaces();
  const ips = [];
  for (const name of Object.keys(nets)) {
    for (const net of nets[name] || []) {
      if (net.family === "IPv4" && !net.internal) ips.push(net.address);
    }
  }
  return ips;
}

function renderTrackPage(alertId) {
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>AEGIS Guardian Live War-Room • ${alertId}</title>
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #090e1a; color: #f8fafc; padding: 16px; }
    .wrap { max-width: 960px; margin: 0 auto; display: grid; gap: 14px; }
    .banner { background: rgba(245,158,11,0.14); border: 1px solid rgba(245,158,11,0.4); color: #fcd34d; padding: 10px 14px; border-radius: 10px; font-size: 12px; font-weight: 600; }
    .card { background: #121a2b; border: 1px solid #23314d; border-radius: 14px; padding: 16px; }
    .row { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; }
    .pill { display: inline-block; padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; }
    .pill-red { background: rgba(239,68,68,0.18); color: #fca5a5; border: 1px solid rgba(239,68,68,0.5); }
    .pill-amber { background: rgba(245,158,11,0.18); color: #fcd34d; border: 1px solid rgba(245,158,11,0.5); }
    .pill-green { background: rgba(16,185,129,0.18); color: #6ee7b7; border: 1px solid rgba(16,185,129,0.5); }
    #map { height: 340px; border-radius: 12px; border: 1px solid #23314d; background: #0b1120; }
    .grid2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(260px, 1fr)); gap: 12px; }
    .btn { border: none; border-radius: 10px; padding: 11px 16px; font-weight: 700; cursor: pointer; font-size: 13px; }
    .btn-amber { background: #f59e0b; color: #090e1a; }
    .btn-green { background: #10b981; color: #090e1a; }
    .muted { color: #94a3b8; font-size: 13px; }
    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; }
  </style>
</head>
<body>
  <div class="wrap">
    <div class="banner">⚠️ SIMULATED HACKATHON PROTOTYPE (CV-P03-005) — Does NOT contact 112 or real emergency services.</div>
    <div class="card">
      <div class="row">
        <div>
          <h2 id="title">AEGIS Guardian Live War-Room</h2>
          <p class="muted" id="subtitle">Alert ID: ${alertId}</p>
        </div>
        <span id="statusBadge" class="pill pill-red">LOADING...</span>
      </div>
      <p id="reasonText" style="margin-top: 10px;"></p>
      <p id="slaBanner" class="muted" style="margin-top: 8px;"></p>
      <div style="margin-top: 12px; display: flex; gap: 10px; flex-wrap: wrap;">
        <button class="btn btn-amber" onclick="ackAlert()">I am responding</button>
        <button class="btn btn-green" onclick="resolveAlert()">Confirm Safety ✓</button>
      </div>
    </div>

    <div class="card">
      <h3 style="margin-bottom: 10px;">Live GPS Trail &amp; Nearby Safe Zones</h3>
      <div id="map"></div>
    </div>

    <div class="grid2">
      <div class="card">
        <h3 style="margin-bottom: 8px;">Encrypted Medical Brief</h3>
        <div id="medicalBox" class="muted">Waiting for SOS data...</div>
      </div>
      <div class="card">
        <h3 style="margin-bottom: 8px;">Safety Circle &amp; Battery</h3>
        <div id="circleBox" class="muted">Waiting for contacts...</div>
      </div>
    </div>
  </div>

  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <script>
    const alertId = ${JSON.stringify(alertId)};
    let map, marker, polyline, safeZonesAdded = false;

    function initMap(lat, lng) {
      if (!map) {
        map = L.map("map").setView([lat, lng], 15);
        L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
          attribution: "&copy; OpenStreetMap"
        }).addTo(map);
        marker = L.marker([lat, lng]).addTo(map).bindPopup("Victim Live Location").openPopup();
        polyline = L.polyline([[lat, lng]], { color: "#ef4444", weight: 4 }).addTo(map);
      }
      if (!safeZonesAdded) {
        safeZonesAdded = true;
        L.circleMarker([lat + 0.0028, lng + 0.0021], { color: "#10b981", radius: 8 })
          .addTo(map).bindPopup("Safe Zone: Police Chowki (450m)");
        L.circleMarker([lat - 0.0022, lng + 0.0031], { color: "#38bdf8", radius: 8 })
          .addTo(map).bindPopup("Safe Zone: Metro Help Desk (600m)");
        L.circleMarker([lat + 0.0038, lng - 0.0026], { color: "#10b981", radius: 8 })
          .addTo(map).bindPopup("Safe Zone: 24x7 Hospital ER (1.2km)");
      }
    }

    async function refresh() {
      const res = await fetch("/api/alert/" + encodeURIComponent(alertId));
      if (!res.ok) return;
      const data = await res.json();
      document.getElementById("title").textContent = (data.userName || "Priya") + " — AEGIS Live War-Room";
      document.getElementById("reasonText").textContent = "Trigger: " + (data.reason || "SOS Active") + " | Scenario: " + (data.scenario || "");
      const badge = document.getElementById("statusBadge");
      badge.textContent = data.status;
      badge.className = "pill " + (data.status === "SAFETY_CONFIRMED" || data.status === "CANCELLED" ? "pill-green" : data.status === "RESPONDED" ? "pill-amber" : "pill-red");

      const sla = document.getElementById("slaBanner");
      if (data.status === "RESPONDED") {
        sla.textContent = "Responder Acknowledged: " + (data.respondingGuardian || "Guardian") + " (Response != Safety Confirmed)";
      } else if (data.status === "BACKUP_ESCALATED") {
        sla.textContent = "10s SLA Exceeded — Escalated to Backup Guardian!";
      } else {
        sla.textContent = "Live GPS updates streaming every 10s • Battery: " + (data.batteryPct || 84) + "%";
      }

      if (data.trail && data.trail.length) {
        const latest = data.trail[data.trail.length - 1];
        initMap(latest.lat, latest.lng);
        marker.setLatLng([latest.lat, latest.lng]);
        polyline.setLatLngs(data.trail.map(p => [p.lat, p.lng]));
        map.panTo([latest.lat, latest.lng]);
      }

      if (data.medical) {
        document.getElementById("medicalBox").innerHTML =
          "<p><strong>Blood Group:</strong> " + data.medical.bloodGroup + "</p>" +
          "<p><strong>Allergies:</strong> " + data.medical.allergies + "</p>" +
          "<p><strong>Medications:</strong> " + data.medical.medications + "</p>" +
          "<p><strong>Care Note:</strong> " + data.medical.emergencyNote + "</p>";
      }
      if (data.contacts) {
        document.getElementById("circleBox").innerHTML = data.contacts
          .map(c => "<p>• <strong>" + c.name + "</strong> (" + c.role + ") — <span class='mono'>" + c.phone + "</span></p>")
          .join("");
      }
    }

    async function ackAlert() {
      await fetch("/ack", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ alertId, guardianName: "Mummy (Web Guardian)" })
      });
      refresh();
    }

    async function resolveAlert() {
      await fetch("/resolve", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ alertId, status: "SAFETY_CONFIRMED" })
      });
      refresh();
    }

    refresh();
    setInterval(refresh, 2000);
  </script>
</body>
</html>`;
}

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") return sendJson(res, 204, {});

  const url = new URL(req.url, `http://localhost:${PORT}`);
  const path = url.pathname;

  if (req.method === "POST" && path === "/alert") {
    const body = await readBody(req);
    const id = body.alertId || `AEG-${Date.now() % 100000}`;
    alerts.set(id, {
      alertId: id,
      userName: body.userName || "Priya Sharma",
      status: body.status || "SOS_ACTIVE",
      reason: body.reason || "Silent Distress Triggered",
      scenario: body.scenario || "Scenario 1",
      batteryPct: body.batteryPct || 84,
      medical: body.medical || null,
      contacts: body.contacts || [],
      respondingGuardian: null,
      createdAt: Date.now(),
      trail: [{ lat: body.lat || 28.495, lng: body.lng || 77.089, label: body.locationLabel || "Start", ts: Date.now() }]
    });
    return sendJson(res, 200, { ok: true, alertId: id, trackUrl: `/track/${id}` });
  }

  if (req.method === "POST" && path === "/location") {
    const body = await readBody(req);
    const item = alerts.get(body.alertId);
    if (item) {
      item.batteryPct = body.batteryPct || item.batteryPct;
      item.trail.push({ lat: body.lat, lng: body.lng, label: body.label || "GPS", ts: Date.now() });
      if (item.trail.length > 50) item.trail.shift();
    }
    return sendJson(res, 200, { ok: true });
  }

  if (req.method === "POST" && path === "/journey") {
    const body = await readBody(req);
    const id = body.journeyId || `JRN-${Date.now() % 10000}`;
    journeys.set(id, { ...body, updatedAt: Date.now() });
    return sendJson(res, 200, { ok: true, journeyId: id });
  }

  if (req.method === "POST" && path === "/ack") {
    const body = await readBody(req);
    const item = alerts.get(body.alertId);
    if (item) {
      item.status = "RESPONDED";
      item.respondingGuardian = body.guardianName || "Guardian";
    }
    return sendJson(res, 200, { ok: true });
  }

  if (req.method === "POST" && path === "/resolve") {
    const body = await readBody(req);
    const item = alerts.get(body.alertId);
    if (item) {
      item.status = body.status || "SAFETY_CONFIRMED";
    }
    return sendJson(res, 200, { ok: true });
  }

  if (req.method === "GET" && path.startsWith("/api/alert/")) {
    const id = decodeURIComponent(path.replace("/api/alert/", ""));
    const item = alerts.get(id);
    if (!item) return sendJson(res, 404, { error: "Alert not found" });
    return sendJson(res, 200, item);
  }

  if (req.method === "GET" && path.startsWith("/track/")) {
    const id = decodeURIComponent(path.replace("/track/", ""));
    res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
    return res.end(renderTrackPage(id));
  }

  if (req.method === "GET" && path === "/") {
    const list = Array.from(alerts.values()).reverse();
    const links = list.length
      ? list.map((a) => `<li><a href="/track/${a.alertId}" style="color:#38bdf8">${a.alertId} — ${a.userName} (${a.status})</a></li>`).join("")
      : "<li>No active alerts yet. Trigger an SOS from the AEGIS Android app!</li>";
    res.writeHead(200, { "Content-Type": "text/html; charset=utf-8" });
    return res.end(`<!DOCTYPE html><html><body style="font-family:sans-serif;background:#090e1a;color:#f8fafc;padding:24px;"><h2>AEGIS Live Guardian Hub</h2><p style="color:#94a3b8;">LAN IPs: ${getLanIps().join(", ") || "localhost"} • Port ${PORT}</p><ul>${links}</ul></body></html>`);
  }

  sendJson(res, 404, { error: "Not found" });
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`AEGIS Live Tracking Server running on http://localhost:${PORT}`);
  const ips = getLanIps();
  if (ips.length) {
    console.log(`Phone LAN IP(s): ${ips.map((ip) => `http://${ip}:${PORT}`).join(" | ")}`);
  }
});
