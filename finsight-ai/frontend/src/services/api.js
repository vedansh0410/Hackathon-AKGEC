import axios from 'axios';

// In Docker: frontend runs on port 3000, nginx proxies /api/ to backend:8080
// In local dev: React proxy in package.json handles /api/ → localhost:8080
// REACT_APP_API_URL can be set in docker-compose for direct backend access
const BASE_URL = process.env.REACT_APP_API_URL || '/api';

const API = axios.create({ baseURL: BASE_URL });

// Attach JWT token to every request
API.interceptors.request.use(config => {
  const token = localStorage.getItem('token');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

// Handle errors globally
API.interceptors.response.use(
  res => res,
  err => {
    // Only redirect to login on 401 for non-auth endpoints
    if (err.response?.status === 401) {
      const url = err.config?.url || '';
      if (!url.includes('/auth/')) {
        localStorage.clear();
        window.location.href = '/login';
      }
    }
    return Promise.reject(err);
  }
);

// ── Auth ──────────────────────────────────────────────────────────────────────
export const register = data => API.post('/auth/register', data);
export const login    = data => API.post('/auth/login', data);

// ── Transactions ──────────────────────────────────────────────────────────────
export const parseSMS          = data => API.post('/transactions/parse', data);
export const getAllTransactions = ()   => API.get('/transactions');
export const getTotalSpend     = ()   => API.get('/transactions/total');
export const getCount          = ()   => API.get('/transactions/count');
export const getMerchantCount  = ()   => API.get('/transactions/merchant-count');
export const getByMerchant     = name => API.get(`/transactions/merchant/${name}`);

// ── Analytics ─────────────────────────────────────────────────────────────────
export const getSummary       = () => API.get('/analytics/summary');
export const getDailySpend    = () => API.get('/analytics/daily');
export const getCategorySpend = () => API.get('/analytics/category');

// ── Notifications ─────────────────────────────────────────────────────────────
export const getNotifications = ()  => API.get('/notifications');
export const getUnreadCount   = ()  => API.get('/notifications/unread-count');
export const markRead         = id  => API.put(`/notifications/${id}/read`);

// ── Export ────────────────────────────────────────────────────────────────────
export const exportCSV = () => {
  const token = localStorage.getItem('token');
  const url = `${BASE_URL}/export/csv`;
  fetch(url, { headers: { Authorization: `Bearer ${token}` } })
    .then(res => res.blob())
    .then(blob => {
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = 'finsight_transactions.csv';
      a.click();
    });
};

export const exportPDF = () => {
  const token = localStorage.getItem('token');
  const url = `${BASE_URL}/export/pdf`;
  fetch(url, { headers: { Authorization: `Bearer ${token}` } })
    .then(res => res.blob())
    .then(blob => {
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = 'finsight_report.pdf';
      a.click();
    });
};

export default API;