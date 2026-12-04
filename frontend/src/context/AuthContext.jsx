
import { createContext, useContext, useState } from 'react';
import { loginUser, registerUser } from '../services/authService';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => {
    try {
      const savedUser = localStorage.getItem('user');
      return savedUser ? JSON.parse(savedUser) : null;
    } catch {
      localStorage.removeItem('user');
      return null;
    }
  });

  const login = async (credentials) => {
    const data = await loginUser(credentials);

    const token = data.token || data.accessToken;

    if (!token) {
      throw new Error('Login response did not contain a JWT token');
    }

    const loggedUser = {
      userId: data.userId,
      name: data.name || credentials.email,
      email: data.email || credentials.email,
      role: data.role
    };

    localStorage.setItem('token', token);
    localStorage.setItem('user', JSON.stringify(loggedUser));

    setUser(loggedUser);

    return loggedUser;
  };

  const register = async (userData) => {
    return await registerUser(userData);
  };

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    setUser(null);
  };

  const isAuthenticated = Boolean(
    user && localStorage.getItem('token')
  );

  return (
    <AuthContext.Provider
      value={{
        user,
        login,
        register,
        logout,
        isAuthenticated
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  return useContext(AuthContext);
};
