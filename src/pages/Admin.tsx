import { useApp } from '../app-context';
import { api } from '../lib/api';
import { DEMO, EP } from '../config';
export default function Admin() {
  const { toast } = useApp();
  const run = () => api(EP.simulate(DEMO), {}).then(() => toast('Simulation started', 'ok')).catch(e => toast(e.message));
  return <div className="panel"><h1>Admin</h1><button onClick={run}>Start demo simulation</button></div>;
}
