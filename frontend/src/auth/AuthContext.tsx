import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useNavigate } from 'react-router-dom';
import { setSessionExpiredHandler } from '../api/client';
import { authApi } from '../api/endpoints';
import { tokens } from '../api/tokens';
import type { Role } from '../api/types';

export interface SessionUser {
  id: number;
  email: string;
  role: Role;
}

interface AuthContextValue {
  user: SessionUser | null;
  login: (email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

/** Lê id, e-mail e papel das claims do access token (a assinatura é validada pelo backend). */
function userFromToken(token: string | null): SessionUser | null {
  if (!token) return null;
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const claims = JSON.parse(atob(payload));
    return { id: claims.id, email: claims.sub, role: claims.role };
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState(() => userFromToken(tokens.access()));
  const navigate = useNavigate();

  useEffect(() => {
    setSessionExpiredHandler(() => {
      setUser(null);
      navigate('/login', { replace: true });
    });
  }, [navigate]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password);
    tokens.save(response);
    setUser(userFromToken(response.accessToken));
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = tokens.refresh();
    if (refreshToken) await authApi.logout(refreshToken).catch(() => undefined);
    tokens.clear();
    setUser(null);
    navigate('/login');
  }, [navigate]);

  const value = useMemo(() => ({ user, login, logout }), [user, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth precisa estar dentro de AuthProvider');
  return context;
}
