import { useState } from 'react';
import { useApp } from '../app-context';
import { api } from '../lib/api';
import { DEMO, EP } from '../config';

export default function Admin() {
  const { toast } = useApp();
  const [count, setCount] = useState(1);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<{generated:number;lastSeq:number}|null>(null);
  const run = async () => {
    setBusy(true); setResult(null);
    try {
      const data = await api<{generated:number;lastSeq:number}>(EP.simulate(DEMO), { balls: count });
      setResult(data); toast(`Generated ${data.generated} deliveries`, 'ok');
    } catch (e: any) { toast(e.message); }
    finally { setBusy(false); }
  };
  return <section className="admin-page">
    <div className="eyebrow">CONTROL ROOM · ADMIN</div>
    <h1>Match operations</h1>
    <p className="muted">Manage the always-live demo match. These controls call the server-protected ADMIN endpoint.</p>
    <div className="admin-grid">
      <article className="panel admin-card"><span className="eyebrow">ACTIVE DEMO</span><h2>India vs Australia</h2><p><span className="live-dot"/> Simulator available · Match ID <code>{DEMO}</code></p>
        <label htmlFor="ball-count">Deliveries to generate</label>
        <select id="ball-count" value={count} onChange={e=>setCount(Number(e.target.value))}>
          {[1,6,12,18,24,30,60].map(n=><option key={n} value={n}>{n} {n===1?'delivery':'deliveries'}</option>)}
        </select>
        <button onClick={run} disabled={busy}>{busy?'Generating…':'▶  Generate deliveries'}</button>
        {result && <div className="success-note" role="status">Generated {result.generated} deliveries. Latest sequence: {result.lastSeq}.</div>}
      </article>
      <article className="panel"><span className="eyebrow">SECURITY</span><h2>Administrator access</h2><p className="muted">Your JWT must contain the ADMIN role. The backend enforces authorization using <code>@PreAuthorize</code>; hiding this page is only a UI convenience.</p><span className="badge">Server-side role enforcement</span></article>
    </div>
  </section>;
}
