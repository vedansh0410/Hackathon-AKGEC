import axios from 'axios';

// If REACT_APP_API_URL is set and non-empty, use it directly
// Otherwise use /api (nginx proxies this to backend:8080)
const BASE_URL = (process.env.REACT_APP_API_URL && process.env.REACT_APP_API_URL.trim() !== '')
  ? process.env.REACT_APP_API_URL
  : '/api';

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
export const login = data => API.post('/auth/login', data);

// ── Transactions ──────────────────────────────────────────────────────────────
export const parseSMS = data => API.post('/transactions/parse', data);
export const getAllTransactions = () => API.get('/transactions');
export const getTotalSpend = () => API.get('/transactions/total');
export const getCount = () => API.get('/transactions/count');
export const getMerchantCount = () => API.get('/transactions/merchant-count');
export const getByMerchant = name => API.get(`/transactions/merchant/${name}`);

// ── Analytics ─────────────────────────────────────────────────────────────────
export const getSummary = () => API.get('/analytics/summary');
export const getDailySpend = () => API.get('/analytics/daily');
export const getCategorySpend = () => API.get('/analytics/category');

// ── Notifications ─────────────────────────────────────────────────────────────
export const getNotifications = () => API.get('/notifications');
export const getUnreadCount = () => API.get('/notifications/unread-count');
export const markRead = id => API.put(`/notifications/${id}/read`);

// ── Export ────────────────────────────────────────────────────────────────────
// Uses fetch() with Authorization header so JWT token is sent correctly
export const exportCSV = async () => {
  try {
    const token = localStorage.getItem('token');
    const res = await fetch(`${BASE_URL}/export/csv`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error('Export failed');
    const blob = await res.blob();
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'finsight_transactions.csv';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(a.href);
  } catch (e) {
    console.error('CSV export error:', e);
    alert('Export failed. Please try again.');
  }
};

export const exportPDF = async () => {
  try {
    const token = localStorage.getItem('token');
    const res = await fetch(`${BASE_URL}/export/pdf`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error('Export failed');
    const blob = await res.blob();
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'finsight_report.pdf';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(a.href);
  } catch (e) {
    console.error('PDF export error:', e);
    alert('Export failed. Please try again.');
  }
};

export default API;