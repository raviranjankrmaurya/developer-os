'use client';

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { useRouter } from 'next/navigation';
import {
  auth as authApi,
  clearTokens,
  getRefreshToken,
  setRefreshHandler,
  storeTokens,
  type Session,
  type User,
} from './api';

type AuthState = {
  user: User | null;
  loading: boolean;
  signIn: (identifier: string, password: string) => Promise<void>;
  signOut: () => Promise<void>;
  reload: () => Promise<void>;
};

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const router = useRouter();

  const applySession = useCallback((session: Session) => {
    storeTokens(session.accessToken, session.refreshToken);
    setUser(session.user);
  }, []);

  const reload = useCallback(async () => {
    try {
      setUser(await authApi.me());
    } catch {
      setUser(null);
    }
  }, []);

  useEffect(() => {
    // One silent refresh attempt, then a single retry, for every 401 in the app.
    setRefreshHandler(async () => {
      const token = getRefreshToken();
      if (!token) return false;
      try {
        applySession(await authApi.refresh(token));
        return true;
      } catch {
        clearTokens();
        setUser(null);
        return false;
      }
    });
    return () => setRefreshHandler(null);
  }, [applySession]);

  useEffect(() => {
    (async () => {
      try {
        setUser(await authApi.me());
      } catch {
        setUser(null);
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  const signIn = useCallback(
    async (identifier: string, password: string) => {
      applySession(await authApi.login(identifier, password));
    },
    [applySession],
  );

  const signOut = useCallback(async () => {
    const refresh = getRefreshToken();
    if (refresh) {
      try {
        await authApi.logout(refresh);
      } catch {
        // Signing out locally must succeed even if the server call does not.
      }
    }
    clearTokens();
    setUser(null);
    router.push('/login');
  }, [router]);

  const value = useMemo<AuthState>(
    () => ({ user, loading, signIn, signOut, reload }),
    [user, loading, signIn, signOut, reload],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
