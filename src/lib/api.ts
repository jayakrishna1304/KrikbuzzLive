import { API } from '../config';
export async function api<T = any>(path: string, body?: object): Promise<T> {
  const token = localStorage.getItem('token');
  const res: Response = await fetch(API + path, {
    method: body ? 'POST' : 'GET',
    headers: { ...(body && { 'Content-Type': 'application/json' }), ...(token && { Authorization: `Bearer ${token}` }) },
    body: body && JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  if (res.status === 401 && token) { localStorage.clear(); location.assign('/login'); }
  if (!res.ok) throw Object.assign(new Error(data.message || data.error || 'Request failed'), { status: res.status });
  return data;
}
