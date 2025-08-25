import { useEffect, useMemo, useState } from "react";
import "./App.css";

const POSITIONS = ["ALL", "QB", "RB", "WR", "TE", "K", "DEF"];

export default function App() {
  const [players, setPlayers] = useState([]);
  const [loading, setLoading] = useState(false);
  const [err, setErr] = useState("");
  const [query, setQuery] = useState("");
  const [pos, setPos] = useState("ALL");

  const [selectedId, setSelectedId] = useState(null);
  const [detail, setDetail] = useState(null);

  const [noteDraft, setNoteDraft] = useState("");
const [saving, setSaving] = useState(false);

useEffect(() => {
  setNoteDraft(detail?.notes ?? "");
}, [detail]);

  const load = async () => {
    try {
      setLoading(true);
      setErr("");
      const res = await fetch("http://localhost:8080/api/players");
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      setPlayers(data);
    } catch (e) {
      setErr(String(e.message || e));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  // fetch a single player's detail when selected
  useEffect(() => {
    if (!selectedId) { setDetail(null); return; }
    (async () => {
      try {
        const res = await fetch(`http://localhost:8080/api/players/${selectedId}/detail`);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        setDetail(await res.json());
      } catch (e) {
        console.error(e);
        setDetail(null);
      }
    })();
  }, [selectedId]);

  const visible = useMemo(() => {
    const q = query.trim().toLowerCase();
    return players.filter(p => {
      const posOk = pos === "ALL" || p.position === pos;
      const qOk =
        !q ||
        p.full_name?.toLowerCase().includes(q) ||
        p.team?.toLowerCase().includes(q);
      return posOk && qOk;
    });
  }, [players, pos, query]);

  return (
    <div className="app">
      <div className="bg-orb" />
      <div className="bg-orb orb-2" />
      <div className={`shell page ${selectedId ? "with-panel" : ""}`}>
        {/* Header */}
        <header className="header">
          <h1 className="title">Fantasy <span>Watchlist</span></h1>
          <p className="subtitle">Filter, click a player, see details on the right.</p>
        </header>

        {/* Toolbar */}
        <div className="toolbar glass">
          <div className="filters">
            {POSITIONS.map(x => (
              <button
                key={x}
                className={`chip ${pos === x ? "active" : ""}`}
                onClick={() => setPos(x)}
              >
                {x}
              </button>
            ))}
            <div className="search">
              <input
                placeholder="Search by name or team…"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
            </div>
          </div>
          <div>
            <button className="btn" onClick={load} disabled={loading}>
              {loading ? <span className="dots"><i/><i/><i/></span> : "Reload"}
            </button>
          </div>
        </div>

        {/* List grid */}
        <div className="list-area">
          {err && <div className="alert glass">Error: {err}</div>}
          {loading && (
            <div className="loader glass">
              <div className="spinner" />
              Loading players…
            </div>
          )}

          {!loading && visible.length === 0 && (
            <div className="empty glass">No players match your filters.</div>
          )}

          <div className="grid">
            {visible.map((p) => (
              <article
                key={p.id}
                className="card glass"
                tabIndex={0}
                onClick={() => setSelectedId(p.id)}
                onKeyDown={(e) => { if (e.key === "Enter") setSelectedId(p.id); }}
              >
                <div className="badge">{p.position}</div>
                <div className="name">{p.full_name}</div>
                <div className="meta">
                  <span className="pill">{p.team}</span>
                </div>
                <div className="actions">
                  <button className="btn subtle">Add to Watchlist</button>
                </div>
              </article>
            ))}
          </div>
        </div>

        {/* Right detail panel */}
        {selectedId && (
          <aside className="detail-panel">
            {!detail ? (
              <div className="panel-card glass">
                <div className="panel-loading">
                  <div className="spinner" />
                  Loading details…
                </div>
              </div>
            ) : (
              <div className="panel-card glass">
                <hr style={{ margin: "14px 0" }} />
                <div className="panel-header">
                  <div>
                    <div className="panel-name">{detail.full_name}</div>
                    <div className="panel-sub">{detail.team} • {detail.position}</div>
                  </div>
                  <button className="close" onClick={() => setSelectedId(null)}>✕</button>
                </div>

                <div className="stats">
                  <Row label="Jersey" value={detail.jersey_number} />
                  <Row label="College" value={detail.college} />
                  <Row label="Age" value={detail.age} />
                  <Row label="Height" value={detail.height} />
                  <Row label="Weight" value={detail.weight} />
                  <Row label="Injury" value={detail.injury_status} />
                </div>

                <div className="trend">
                  <div className="chip add">Adds (24h): {detail.adds_24h}</div>
                  <div className="chip drop">Drops (24h): {detail.drops_24h}</div>
                </div>
                <div className="notes">
  <div className="notes-head">
    <b>Notes</b>
    <button className="btn" onClick={saveNotes} disabled={saving}>
      {saving ? "Saving…" : "Save"}
    </button>
  </div>
  <textarea
    className="notes-textarea"
    value={noteDraft}
    onChange={e => setNoteDraft(e.target.value)}
    placeholder="Type your scouting notes…"
  />
</div>
              </div>
            )}
          </aside>
        )}
      </div>

      <footer className="footer">Built for learning: React + Spring Boot + MySQL</footer>
    </div>
  );
}

function Row({ label, value }) {
  return (
    <div>
      <span className="stat-label">{label}</span>
      <b className="stat-value">{value ?? "—"}</b>
    </div>
  );
}


async function saveNotes() {
  if (!selectedId) return;
  try {
    setSaving(true);
    const res = await fetch(`http://localhost:8080/api/players/${selectedId}/notes`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ notes: noteDraft ?? "" }),
    });
    const js = await res.json();
    if (!res.ok) {
      throw new Error(js?.error || `HTTP ${res.status}`);
    }
    // keep UI in sync
    setDetail(d => d ? { ...d, notes: noteDraft ?? "" } : d);
  } catch (e) {
    alert(`Save failed: ${e.message || e}`);
    console.error(e);
  } finally {
    setSaving(false);
  }
}