
import { API } from '../config';

export type ApiError = Error & {
  status?: number;
  data?: unknown;
};

type HttpMethod =
  | 'GET'
  | 'POST'
  | 'PUT'
  | 'PATCH'
  | 'DELETE';

export async function api<T = any>(
  path: string,
  body?: unknown,
  method?: HttpMethod
): Promise<T> {
  const token = localStorage.getItem('token');

  const verb: HttpMethod =
    method ?? (body === undefined ? 'GET' : 'POST');

  const headers: HeadersInit = {
    Accept: 'application/json',

    ...(body !== undefined
      ? { 'Content-Type': 'application/json' }
      : {}),

    ...(token
      ? { Authorization: `Bearer ${token}` }
      : {}),
  };

  let response: Response;

  try {
    response = await fetch(`${API}${path}`, {
      method: verb,
      headers,

      ...(body !== undefined
        ? { body: JSON.stringify(body) }
        : {}),
    });
  } catch {
    const error = new Error(
      'Unable to connect to the server. Check your internet connection.'
    ) as ApiError;

    throw error;
  }

  // Handle empty responses, including HTTP 204.
  const responseText = await response.text();

  let data: any = {};

  if (responseText.trim()) {
    try {
      data = JSON.parse(responseText);
    } catch {
      data = { message: responseText };
    }
  }

  // Session expired or token invalid.
  if (response.status === 401 && token) {
    localStorage.removeItem('token');
    localStorage.removeItem('user');

    if (window.location.pathname !== '/login') {
      window.location.assign('/login');
    }
  }

  if (!response.ok) {
    const error = new Error(
      data?.message ??
      data?.error ??
      `Request failed (${response.status})`
    ) as ApiError;

    error.status = response.status;
    error.data = data;

    throw error;
  }

  return data as T;
}
