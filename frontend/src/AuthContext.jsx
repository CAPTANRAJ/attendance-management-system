import { createContext, useContext, useState } from 'react';
import { api, clearAuth, getSavedUser, getToken, saveAuth } from './api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (getToken() ? getSavedUser() : null));

  async function login(username, password) {
    const res = await api('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
    const loggedIn = { username: res.username, role: res.role };
    saveAuth(res.token, loggedIn);
    setUser(loggedIn);
    return loggedIn;
  }

  async function register(username, email, password) {
    return api('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ username, email, password }),
    });
  }

  function logout() {
    clearAuth();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout, isAdmin: user?.role === 'ADMIN' }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
