import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../services/api.js';

const AuthContext = createContext();

export function useAuth() {
  return useContext(AuthContext);
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (token) {
      api.defaults.headers.common['Authorization'] = `Bearer ${token}`;
      const userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}');
      if (userInfo && userInfo.email) {
        setUser(userInfo);
      }
    }
    setLoading(false);
  }, []);

  const login = async (email, password) => {
    try {
      if (!email || !password) {
        return { success: false, error: 'Email and password are required' };
      }

      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(email)) {
        return { success: false, error: 'Please enter a valid email address' };
      }

      if (password.length < 6) {
        return { success: false, error: 'Password must be at least 6 characters long' };
      }

  // normalize email to avoid case / trailing-space mismatch with backend
  const loginData = { email: email.trim().toLowerCase(), password };

      const response = await api.post('/auth/login', loginData);

      const { token, memberId, email: userEmail, name, orgId, orgName, role } = response.data;

      if (!token) return { success: false, error: 'Invalid response from server' };

      localStorage.setItem('token', token);
      localStorage.setItem(
        'userInfo',
        JSON.stringify({ memberId, email: userEmail, name, orgId, orgName, role })
      );

      api.defaults.headers.common['Authorization'] = `Bearer ${token}`;

      setUser({ memberId, email: userEmail, name, orgId, orgName, role });

      return { success: true };
    } catch (error) {
      console.error('Login error:', error);

      // Try to extract a meaningful error message from backend / network layer
      let message = 'Login failed';
      const data = error.response?.data;

      if (typeof data === 'string') {
        // Backend returned plain string like "Authentication failed: Invalid password"
        message = data;
      } else if (data?.detail) {
        message = data.detail;
      } else if (data?.message) {
        message = data.message;
      } else if (data?.title || data?.error) {
        message = data.title || data.error;
      } else if (error.userMessage) {
        // Set in api interceptor for network/CORS issues
        message = error.userMessage;
      }

      return { success: false, error: message };
    }
  };

  const register = async (...args) => {
    try {
      const response = await api.post('/auth/register', {
        orgName: args[0],
        orgEmail: args[1],
        adminName: args[2],
        adminEmail: args[3],
        adminPassword: args[4],
      });

      return { success: true, data: response.data };
    } catch (error) {
      return { success: false, error: error.response?.data?.message || 'Registration failed' };
    }
  };

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('userInfo');
    delete api.defaults.headers.common['Authorization'];
    setUser(null);
  };

  const hasRole = (roleName) => {
    if (!user || !user.role) return false;
    return user.role === roleName;
  };

  const hasPermission = (permissionName) => {
    if (!user) return false;
    if (user.role === 'Admin') return true;

    // Simple built-in mapping until backend RBAC permissions are fully wired into the token
    const managerPerms = [
      'VIEW_DASHBOARD',
      'VIEW_ANALYTICS',
      'MANAGE_WORKFLOW',
      'ASSIGN_TICKET',
    ];
    const salesRepPerms = [
      'CREATE_LEAD',
      'UPDATE_LEAD',
      'VIEW_DASHBOARD',
      'VIEW_ANALYTICS',
    ];
    const userPerms = ['VIEW_DASHBOARD'];

    const role = user.role;
    if (role === 'Manager') return managerPerms.includes(permissionName);
    if (role === 'Sales Rep') return salesRepPerms.includes(permissionName);
    if (role === 'User') return userPerms.includes(permissionName);
    return false;
  };

  const value = {
    user,
    login,
    register,
    logout,
    loading,
    hasRole,
    hasPermission,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
