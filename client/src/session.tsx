import { useQueryClient } from '@tanstack/react-query';
import { createContext, use, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { authService } from '@/api/auth-service';
import { clearTokens, refreshSession, setSessionExpiredHandler, storeTokens } from '@/api/http';
import { connectLive } from '@/api/live';
import type { User } from '@/api/types';

const NOTIFICATION_DELAY_MS = 1500;

type Status = 'loading' | 'offline' | 'signedOut' | 'signedIn';

type Session = {
  status: Status;
  user: User | null;
  restore: () => Promise<void>;
  signIn: (email: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
};

const SessionContext = createContext<Session | null>(null);

export function SessionProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<Status>('loading');
  const [user, setUser] = useState<User | null>(null);

  const end = useCallback(() => {
    queryClient.clear();
    setUser(null);
    setStatus('signedOut');
  }, [queryClient]);

  const restore = useCallback(async () => {
    try {
      const auth = await refreshSession();
      setUser(auth?.user ?? null);
      setStatus(auth ? 'signedIn' : 'signedOut');
    } catch {
      setStatus('offline');
    }
  }, []);

  useEffect(() => {
    setSessionExpiredHandler(end);
    const start = setTimeout(restore, 0);
    return () => clearTimeout(start);
  }, [end, restore]);

  useEffect(() => {
    if (status !== 'signedIn') {
      return undefined;
    }
    let refresh: ReturnType<typeof setTimeout> | undefined;
    const disconnect = connectLive(() => {
      void queryClient.invalidateQueries();
      clearTimeout(refresh);
      refresh = setTimeout(
        () => void queryClient.invalidateQueries({ queryKey: ['notifications'] }),
        NOTIFICATION_DELAY_MS,
      );
    });
    return () => {
      clearTimeout(refresh);
      disconnect();
    };
  }, [status, queryClient]);

  const signIn = useCallback(
    async (email: string, password: string) => {
      const auth = await authService.login({ email, password });
      queryClient.clear();
      await storeTokens(auth);
      setUser(auth.user);
      setStatus('signedIn');
    },
    [queryClient],
  );

  const signOut = useCallback(async () => {
    await authService.logout().catch(() => undefined);
    await clearTokens();
    end();
  }, [end]);

  const value = useMemo(() => ({ status, user, restore, signIn, signOut }), [status, user, restore, signIn, signOut]);
  return <SessionContext value={value}>{children}</SessionContext>;
}

export function useSession(): Session {
  const session = use(SessionContext);
  if (!session) {
    throw new Error('SessionProvider is missing');
  }
  return session;
}
