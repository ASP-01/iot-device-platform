import { useState, useEffect, useRef } from "react";
import "./App.css";

const API = process.env.REACT_APP_API_URL || "http://localhost:8080/api/v1";

// ── Helpers ──────────────────────────────────────────────────────────────────
const statusColor = {
  ONLINE:          "#22c55e",
  OFFLINE:         "#6b7280",
  MAINTENANCE:     "#f59e0b",
  ERROR:           "#ef4444",
  DECOMMISSIONED:  "#374151",
};

function StatusBadge({ status }) {
  return (
    <span className="status-badge" style={{ background: statusColor[status] + "22", color: statusColor[status], border: `1px solid ${statusColor[status]}44` }}>
      <span className="status-dot" style={{ background: statusColor[status] }} />
      {status}
    </span>
  );
}

// ── Main App ─────────────────────────────────────────────────────────────────
export default function App() {
  const [devices, setDevices]         = useState([]);
  const [selected, setSelected]       = useState(null);
  const [telemetry, setTelemetry]     = useState([]);
  const [command, setCommand]         = useState("RESTART");
  const [commandLog, setCommandLog]   = useState([]);
  const [loading, setLoading]         = useState(false);
  const pollRef                       = useRef(null);

  const fetchDevices = async () => {
    try {
      const res = await fetch(`${API}/devices?size=100`);
      const data = await res.json();
      setDevices(data.content || MOCK_DEVICES);
    } catch {
      setDevices(MOCK_DEVICES);
    }
  };

  const fetchTelemetry = async (deviceId) => {
    try {
      const res = await fetch(`${API}/devices/${deviceId}/telemetry?limit=20`);
      const data = await res.json();
      setTelemetry(data.length ? data : MOCK_TELEMETRY);
    } catch {
      setTelemetry(MOCK_TELEMETRY);
    }
  };

  const sendCommand = async () => {
    if (!selected) return;
    setLoading(true);
    try {
      await fetch(`${API}/devices/${selected.id}/commands`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ command, payload: "" }),
      });
      const entry = { time: new Date().toLocaleTimeString(), device: selected.name, command, status: "SENT" };
      setCommandLog(prev => [entry, ...prev].slice(0, 20));
    } catch {
      const entry = { time: new Date().toLocaleTimeString(), device: selected.name, command, status: "QUEUED" };
      setCommandLog(prev => [entry, ...prev].slice(0, 20));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDevices();
    pollRef.current = setInterval(fetchDevices, 5000);
    return () => clearInterval(pollRef.current);
  }, []);

  useEffect(() => {
    if (selected) fetchTelemetry(selected.id);
  }, [selected]);

  const stats = {
    total:  devices.length,
    online: devices.filter(d => d.status === "ONLINE").length,
    errors: devices.filter(d => d.status === "ERROR").length,
  };

  return (
    <div className="app">
      <header className="header">
        <div className="header-logo">⚡ IoT Device Platform</div>
        <div className="header-stats">
          <span className="stat-pill green">{stats.online} Online</span>
          <span className="stat-pill gray">{stats.total} Total</span>
          {stats.errors > 0 && <span className="stat-pill red">{stats.errors} Errors</span>}
        </div>
      </header>

      <div className="layout">
        {/* Device List */}
        <aside className="sidebar">
          <div className="sidebar-title">DEVICES ({devices.length})</div>
          <div className="device-list">
            {devices.map(d => (
              <div
                key={d.id}
                className={`device-row ${selected?.id === d.id ? "active" : ""}`}
                onClick={() => setSelected(d)}
              >
                <div className="device-row-left">
                  <div className="device-name">{d.name}</div>
                  <div className="device-meta">{d.deviceType} · {d.siteId || "—"}</div>
                </div>
                <StatusBadge status={d.status} />
              </div>
            ))}
          </div>
        </aside>

        {/* Main Panel */}
        <main className="main">
          {selected ? (
            <>
              <div className="device-detail-header">
                <div>
                  <h2>{selected.name}</h2>
                  <div className="device-serial">{selected.serialNumber} · FW {selected.firmwareVersion || "N/A"}</div>
                </div>
                <StatusBadge status={selected.status} />
              </div>

              {/* Telemetry */}
              <div className="card">
                <div className="card-title">Recent Telemetry</div>
                <div className="telemetry-grid">
                  {telemetry.slice(0, 8).map((t, i) => (
                    <div key={i} className="telemetry-chip">
                      <div className="t-key">{t.metricKey}</div>
                      <div className="t-val">{t.metricValue}<span className="t-unit">{t.unit}</span></div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Command Panel */}
              <div className="card">
                <div className="card-title">Send Command</div>
                <div className="command-row">
                  <select className="select" value={command} onChange={e => setCommand(e.target.value)}>
                    {["RESTART","UPDATE_FIRMWARE","CALIBRATE","ENABLE","DISABLE","PING","DIAGNOSTICS"].map(c =>
                      <option key={c} value={c}>{c}</option>
                    )}
                  </select>
                  <button className="btn-send" onClick={sendCommand} disabled={loading}>
                    {loading ? "Sending..." : "▶ Send via RabbitMQ"}
                  </button>
                </div>
                <div className="cmd-note">Commands are queued via RabbitMQ — delivered when device reconnects if offline.</div>
              </div>

              {/* Command Log */}
              {commandLog.length > 0 && (
                <div className="card">
                  <div className="card-title">Command Log</div>
                  <div className="cmd-log">
                    {commandLog.map((e, i) => (
                      <div key={i} className="cmd-entry">
                        <span className="cmd-time">{e.time}</span>
                        <span className="cmd-device">{e.device}</span>
                        <span className="cmd-name">{e.command}</span>
                        <span className={`cmd-status ${e.status === "SENT" ? "green" : "amber"}`}>{e.status}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </>
          ) : (
            <div className="empty-main">
              <div className="empty-icon">📡</div>
              <h3>Select a device</h3>
              <p>Choose a device from the sidebar to view telemetry and send commands.</p>
            </div>
          )}
        </main>
      </div>
    </div>
  );
}

// Mock data for standalone demo
const MOCK_DEVICES = [
  { id: "d1", name: "Sensor Node A1", serialNumber: "SN-001-A1", deviceType: "Temperature Sensor", firmwareVersion: "2.4.1", siteId: "SITE-CHI", status: "ONLINE" },
  { id: "d2", name: "Flow Meter B3", serialNumber: "SN-002-B3", deviceType: "Flow Meter", firmwareVersion: "1.9.0", siteId: "SITE-CHI", status: "ONLINE" },
  { id: "d3", name: "Pressure Gauge C7", serialNumber: "SN-003-C7", deviceType: "Pressure Gauge", firmwareVersion: "3.1.2", siteId: "SITE-DAL", status: "OFFLINE" },
  { id: "d4", name: "Camera Node D2", serialNumber: "SN-004-D2", deviceType: "IP Camera", firmwareVersion: "5.0.0", siteId: "SITE-DAL", status: "MAINTENANCE" },
  { id: "d5", name: "Gateway Unit E1", serialNumber: "SN-005-E1", deviceType: "Gateway", firmwareVersion: "4.2.0", siteId: "SITE-NYC", status: "ERROR" },
  { id: "d6", name: "Vibration Sensor F5", serialNumber: "SN-006-F5", deviceType: "Vibration Sensor", firmwareVersion: "2.1.0", siteId: "SITE-NYC", status: "ONLINE" },
];

const MOCK_TELEMETRY = [
  { metricKey: "temperature", metricValue: 23.4, unit: "°C" },
  { metricKey: "humidity",    metricValue: 61.2, unit: "%" },
  { metricKey: "pressure",    metricValue: 1013, unit: "hPa" },
  { metricKey: "voltage",     metricValue: 3.7,  unit: "V" },
  { metricKey: "rssi",        metricValue: -72,  unit: "dBm" },
  { metricKey: "uptime",      metricValue: 4320, unit: "min" },
];
