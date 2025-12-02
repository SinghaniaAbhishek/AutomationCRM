import axios from 'axios';

export const API_URL = (import.meta.env?.VITE_API_URL || 'http://localhost:8090/api').replace(/\/$/, '');

console.log('[API] API_URL configured as:', API_URL);
console.log('[API] Environment:', import.meta.env?.MODE || 'development');

const api = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  },
  timeout: 10000, // 10 second timeout
});

// Request interceptor to add auth token and logging
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    
    // Log request details for debugging
    const timestamp = new Date().toISOString();
    const requestId = `${Date.now()}-${Math.random().toString(36).substr(2, 9)}`;
    config.requestId = requestId;
    config.requestTime = timestamp;
    
    console.log(`%c[API Request #${requestId}]`, 'color: #0ea5e9; font-weight: bold;', {
      timestamp,
      method: config.method?.toUpperCase(),
      url: config.url,
      baseURL: config.baseURL,
      fullURL: `${config.baseURL}${config.url}`,
      headers: {
        'Content-Type': config.headers['Content-Type'],
        'Authorization': config.headers.Authorization ? 'Bearer [TOKEN]' : 'None',
        'Accept': config.headers['Accept'],
      },
      data: config.data ? JSON.parse(JSON.stringify(config.data)) : 'No body',
      timeout: config.timeout,
    });
    
    return config;
  },
  (error) => {
    console.error('[API] Request interceptor error:', error);
    return Promise.reject(error);
  }
);

// Response interceptor to handle auth errors and logging
api.interceptors.response.use(
  (response) => {
    // Log successful responses for debugging
    const requestId = response.config.requestId || 'unknown';
    const requestTime = response.config.requestTime || 'unknown';
    const responseTime = new Date().toISOString();
    const duration = response.config.requestTime 
      ? new Date(responseTime) - new Date(response.config.requestTime) 
      : 'unknown';
    
    console.log(`%c[API Response #${requestId}] SUCCESS`, 'color: #10b981; font-weight: bold;', {
      timestamp: responseTime,
      requestTime,
      duration: typeof duration === 'number' ? `${duration}ms` : duration,
      status: response.status,
      statusText: response.statusText,
      url: response.config.url,
      dataSize: JSON.stringify(response.data).length,
      data: response.data
    });
    
    return response;
  },
  (error) => {
    // Log error responses for debugging with backend message
    const requestId = error.config?.requestId || 'unknown';
    
    let backendMessage;
    if (typeof error.response?.data === 'string') {
      backendMessage = error.response.data;
    } else if (error.response?.data?.detail) {
      backendMessage = error.response.data.detail;
    } else if (error.response?.data?.title || error.response?.data?.message) {
      backendMessage = `${error.response?.data?.title || 'Error'}: ${error.response?.data?.message || ''}`.trim();
    } else if (error.response?.data) {
      backendMessage = JSON.stringify(error.response?.data);
    } else {
      backendMessage = error.message;
    }

    if (error.response) {
      // Server responded with error status
      console.error(`%c[API Response #${requestId}] ERROR`, 'color: #ef4444; font-weight: bold;', {
        timestamp: new Date().toISOString(),
        status: error.response?.status,
        statusText: error.response?.statusText,
        url: error.config?.url,
        errorMessage: backendMessage,
        errorData: error.response?.data,
        errorHeaders: error.response?.headers,
      });
    } else if (error.request) {
      // Request was made but no response received (network error)
      console.error(`%c[API Request #${requestId}] NO RESPONSE`, 'color: #f97316; font-weight: bold;', {
        timestamp: new Date().toISOString(),
        url: error.config?.url,
        message: 'Request was made but no response received from server',
        possibleCauses: [
          'Backend server is not running',
          'Network connectivity issue',
          'CORS configuration issue',
          'Firewall blocking connection',
          'Server port is incorrect'
        ],
        solution: 'Check if backend server is running on http://localhost:8090'
      });
      
      error.userMessage = 'Backend is not reachable. Please check if the server is running.';
    } else {
      // Error in request setup
      console.error(`%c[API Request #${requestId}] SETUP ERROR`, 'color: #a855f7; font-weight: bold;', {
        timestamp: new Date().toISOString(),
        message: error.message,
        stack: error.stack
      });
    }
    
    // Handle 401 Unauthorized - redirect to login
    if (error.response?.status === 401) {
      console.warn('[API] 401 Unauthorized - clearing auth and redirecting to login');
      localStorage.removeItem('token');
      localStorage.removeItem('userInfo');
      
      // Only redirect if not already on login page
      if (window.location.pathname !== '/login') {
        window.location.href = '/login';
      }
    }
    
    return Promise.reject(error);
  }
);

export default api;
