import { API_URL } from '@/config';
import { ApiError } from './errors';
import { tokenStorage } from './token-storage';
import type { AuthResponse } from './types';

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
type Options = { body?: unknown; query?: Record<string, string | number | undefined>; anonymous?: boolean };

const TIMEOUT_MS = 15000;

let accessToken: string | null = null;
let refreshing: Promise<AuthResponse | null> | null = null;
let onSessionExpired: () => void = () => {};

export function setSessionExpiredHandler(handler: () => void) {
  onSessionExpired = handler;
}

export async function storeTokens(auth: AuthResponse) {
  accessToken = auth.accessToken;
  await tokenStorage.write(auth.refreshToken);
}

export async function clearTokens() {
  accessToken = null;
  await tokenStorage.clear();
}

async function send<T>(method: Method, path: string, { body, query, anonymous }: Options): Promise<T> {
  const params = new URLSearchParams();
  Object.entries(query ?? {}).forEach(([key, value]) => {
    if (value !== undefined && value !== '') {
      params.append(key, String(value));
    }
  });
  const search = params.toString();
  const headers: Record<string, string> = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (!anonymous && accessToken) {
    headers.Authorization = `Bearer ${accessToken}`;
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), TIMEOUT_MS);
  let response: Response;
  let text: string;
  try {
    response = await fetch(`${API_URL}${path}${search ? `?${search}` : ''}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: controller.signal,
    });
    text = await response.text();
  } catch {
    throw new ApiError(0, 'Network request failed');
  } finally {
    clearTimeout(timeout);
  }

  let data: unknown;
  try {
    data = text ? JSON.parse(text) : undefined;
  } catch {
    data = undefined;
  }
  if (!response.ok) {
    const problem = (data ?? {}) as { detail?: string; errors?: Record<string, string> };
    throw new ApiError(response.status, problem.detail ?? '', problem.errors);
  }
  return data as T;
}

export function refreshSession(): Promise<AuthResponse | null> {
  refreshing ??= tokenStorage
    .exclusive(async () => {
      const refreshToken = await tokenStorage.read();
      if (!refreshToken) {
        return null;
      }
      try {
        const auth = await send<AuthResponse>('POST', '/auth/refresh', { body: { refreshToken }, anonymous: true });
        await storeTokens(auth);
        return auth;
      } catch (error) {
        if (error instanceof ApiError && [400, 401, 403].includes(error.status)) {
          await clearTokens();
          return null;
        }
        throw error;
      }
    })
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

export async function request<T>(method: Method, path: string, options: Options = {}): Promise<T> {
  try {
    return await send<T>(method, path, options);
  } catch (error) {
    if (options.anonymous || !(error instanceof ApiError) || error.status !== 401) {
      throw error;
    }
    const auth = await refreshSession();
    if (!auth) {
      onSessionExpired();
      throw error;
    }
    return send<T>(method, path, options);
  }
}
