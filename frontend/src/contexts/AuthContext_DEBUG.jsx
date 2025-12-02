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
        console.log('[AuthContext] Restored user from localStorage:', userInfo);
      }
    } else {
      console.log('[AuthContext] No token found in localStorage');
    }
    setLoading(false);
  }, []);

  const login = async (email, password) => {
    try {
      console.log('[AuthContext.login] Starting login process...');
      console.log('[AuthContext.login] Email:', email);
      console.log('[AuthContext.login] Password length:', password ? password.length : 0);

      if (!email || !password) {
        console.warn('[AuthContext.login] Validation failed: Missing email or password');
        return { success: false, error: 'Email and password are required' };
      }

      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      if (!emailRegex.test(email)) {
        console.warn('[AuthContext.login] Validation failed: Invalid email format');
        return { success: false, error: 'Please enter a valid email address' };
      }

      if (password.length < 6) {
        console.warn('[AuthContext.login] Validation failed: Password too short');
        return { success: false, error: 'Password must be at least 6 characters long' };
      }

      // Normalize email to avoid case / trailing-space mismatch with backend
      const loginData = { email: email.trim().toLowerCase(), password };
      
      console.log('[AuthContext.login] Form validation passed');
      console.log('[AuthContext.login] Normalized login data:', { 
        email: loginData.email,
        passwordLength: loginData.password.length
      });

      console.log('[AuthContext.login] Making API request to /auth/login...');
      const startTime = performance.now();

      const response = await api.post('/auth/login', loginData);
      
      const endTime = performance.now();
      const duration = endTime - startTime;

      console.log('[AuthContext.login] API request completed in', duration.toFixed(2), 'ms');
      console.log('[AuthContext.login] Response status:', response.status);
      console.log('[AuthContext.login] Response data:', response.data);

      const { token, memberId, email: userEmail, name, orgId, orgName, role } = response.data;

      if (!token) {
        console.error('[AuthContext.login] Error: No token in response');
        return { success: false, error: 'Invalid response from server' };
      }

      console.log('[AuthContext.login] Token received, length:', token.length);
      console.log('[AuthContext.login] Storing user info in localStorage...');

      localStorage.setItem('token', token);
      localStorage.setItem(
        'userInfo',
        JSON.stringify({ memberId, email: userEmail, name, orgId, orgName, role })
      );

      api.defaults.headers.common['Authorization'] = `Bearer ${token}`;

      const userData = { memberId, email: userEmail, name, orgId, orgName, role };
      setUser(userData);

      console.log('[AuthContext.login] Login successful!');
      console.log('[AuthContext.login] User data set:', userData);

      return { success: true };
    } catch (error) {
      console.error('[AuthContext.login] Login error caught');
      console.error('[AuthContext.login] Error object:', error);
      console.error('[AuthContext.login] Error message:', error.message);

      if (error.response) {
        console.error('[AuthContext.login] Response status:', error.response.status);
        console.error('[AuthContext.login] Response data:', error.response.data);
        console.error('[AuthContext.login] Response headers:', error.response.headers);
      } else if (error.request) {
        console.error('[AuthContext.login] Request was made but no response received');
        console.error('[AuthContext.login] Request details:', error.request);
      } else {
        console.error('[AuthContext.login] Error in request setup:', error.message);
      }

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

      console.error('[AuthContext.login] Final error message:', message);

      return { success: false, error: message };
    }
  };

  const register = async (...args) => {
    try {
      console.log('[AuthContext.register] Starting registration process...');
      const response = await api.post('/auth/register', {
        orgName: args[0],
        orgEmail: args[1],
        adminName: args[2],
        adminEmail: args[3],
        adminPassword: args[4],
      });

      console.log('[AuthContext.register] Registration successful');
      return { success: true, data: response.data };
    } catch (error) {
      console.error('[AuthContext.register] Registration failed:', error);
      return { success: false, error: error.response?.data?.message || 'Registration failed' };
    }
  };

  const logout = () => {
    console.log('[AuthContext.logout] Logging out user...');
    localStorage.removeItem('token');
    localStorage.removeItem('userInfo');
    delete api.defaults.headers.common['Authorization'];
    setUser(null);
    console.log('[AuthContext.logout] User logged out successfully');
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
