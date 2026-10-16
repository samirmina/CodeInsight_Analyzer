import axios from 'axios';

// Use relative path - Vite proxy will forward to backend
const api = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Add detailed request/response interceptors for debugging
api.interceptors.request.use(
  config => {
    console.log('[API Request]', {
      method: config.method,
      url: config.url,
      baseURL: config.baseURL,
      fullURL: `${config.baseURL}${config.url}`,
      data: config.data,
      headers: config.headers
    });
    return config;
  },
  error => {
    console.error('[API Request Error]', error);
    return Promise.reject(error);
  }
);

api.interceptors.response.use(
  response => {
    console.log('[API Response]', {
      status: response.status,
      statusText: response.statusText,
      data: response.data
    });
    return response;
  },
  error => {
    console.error('[API Response Error]', {
      message: error.message,
      code: error.code,
      status: error.response?.status,
      statusText: error.response?.statusText,
      data: error.response?.data,
      headers: error.response?.headers,
      config: {
        url: error.config?.url,
        baseURL: error.config?.baseURL,
        method: error.config?.method
      }
    });
    
    // Provide specific error messages
    if (error.response) {
      // Server responded with error status
      const status = error.response.status;
      const data = error.response.data;
      
      if (status === 403) {
        console.error('❌ 403 FORBIDDEN - Possible causes:');
        console.error('  1. Backend authentication is enabled but no API key provided');
        console.error('  2. CORS is blocking the request (check backend logs)');
        console.error('  3. Backend security configuration issue');
        console.error('Response data:', data);
      } else if (status === 401) {
        console.error('❌ 401 UNAUTHORIZED - Authentication required');
      } else if (status === 500) {
        console.error('❌ 500 INTERNAL SERVER ERROR - Check backend logs');
      } else if (status === 404) {
        console.error('❌ 404 NOT FOUND - Endpoint may not exist');
      }
    } else if (error.request) {
      // Request was made but no response
      console.error('❌ NO RESPONSE - Backend may not be running');
      console.error('  Check: http://localhost:8082/health');
    } else {
      // Something else happened
      console.error('❌ REQUEST ERROR:', error.message);
    }
    
    return Promise.reject(error);
  }
);

export const analysisAPI = {
  // Health check
  health: () => api.get('/health'),
  
  // Get API info
  getInfo: () => api.get('/info'),

  // Start analysis
  startAnalysis: (projectPath, projectName) =>
    api.post('/analysis/start', { projectPath, projectName }),

  // Get analysis status
  getStatus: (id) => api.get(`/analysis/status/${id}`),

  // Get analysis results
  getResults: (id) => api.get(`/analysis/results/${id}`),
  
  // Get analysis files
  getFiles: (id) => api.get(`/analysis/files/${id}`),
};

export default api;
