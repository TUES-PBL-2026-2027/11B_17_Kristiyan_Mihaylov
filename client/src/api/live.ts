import { API_URL } from '@/config';
import { liveToken } from './http';

const TOKEN_NEEDED = 4401;
const MAX_DELAY_MS = 30000;

function liveUrl(): string {
  const base = API_URL.startsWith('/') ? `${window.location.origin}${API_URL}` : API_URL;
  return `${base.replace(/^http/, 'ws')}/live`;
}

export function connectLive(onChange: () => void): () => void {
  let socket: WebSocket | undefined;
  let retry: ReturnType<typeof setTimeout> | undefined;
  let failures = 0;
  let stopped = false;

  const retryLater = (renewToken: boolean) => {
    if (!stopped) {
      retry = setTimeout(() => void open(renewToken), Math.min(MAX_DELAY_MS, 1000 * 2 ** failures));
      failures += 1;
    }
  };

  const open = async (renewToken: boolean) => {
    let token: string | null;
    try {
      token = await liveToken(renewToken);
    } catch {
      retryLater(renewToken);
      return;
    }
    if (stopped || !token) {
      return;
    }
    const current = new WebSocket(liveUrl());
    socket = current;
    current.onopen = () => current.send(token);
    current.onmessage = () => {
      failures = 0;
      onChange();
    };
    current.onclose = ({ code }) => retryLater(code === TOKEN_NEEDED);
  };

  void open(false);
  return () => {
    stopped = true;
    clearTimeout(retry);
    socket?.close();
  };
}
