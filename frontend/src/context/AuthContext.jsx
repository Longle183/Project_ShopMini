import React, { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { api, tokenStorage } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => tokenStorage.getUser());
  const [loading, setLoading] = useState(Boolean(tokenStorage.getAccessToken()));

  const refreshProfile = useCallback(async () => {
    if (!tokenStorage.getAccessToken()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const { data } = await api.get('/api/v1/users/me');
      setUser(data);
      tokenStorage.setUser(data);
    } catch {
      tokenStorage.clear();
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshProfile();
  }, [refreshProfile]);

  useEffect(() => {
    const handleExpired = () => {
      tokenStorage.clear();
      setUser(null);
    };
    window.addEventListener('shopmini:auth-expired', handleExpired);
    return () => window.removeEventListener('shopmini:auth-expired', handleExpired);
  }, []);

  const login = async (email, password) => {
    const { data } = await api.post('/api/v1/auth/login', { email, password }, { skipAuth: true });
    tokenStorage.setSession(data);
    setUser(data.user);
    return data.user;
  };

  const register = async ({ email, password, fullName, phone }) => {
    const { data } = await api.post(
      '/api/v1/auth/register',
      { email, password, fullName, phone },
      { skipAuth: true }
    );
    tokenStorage.setSession(data);
    setUser(data.user);
    return data.user;
  };

  const logout = async () => {
    const refreshToken = tokenStorage.getRefreshToken();
    try {
      if (refreshToken) {
        await api.post('/api/v1/auth/logout', { refreshToken }, { skipAuth: true });
      }
    } catch {
      // Ignore logout network errors
    } finally {
      tokenStorage.clear();
      setUser(null);
    }
  };

  const isAdmin = user?.role === 'ADMIN';

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAdmin,
        login,
        register,
        logout,
        refreshProfile,
        setUser: (u) => {
          setUser(u);
          tokenStorage.setUser(u);
        },
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
