import axios from 'axios';

const API_BASE = '/api';

const api = axios.create({
  baseURL: API_BASE,
  headers: { 'Content-Type': 'application/json' }
});

// Dashboard
export const getDashboard = () => api.get('/dashboard');

// Scheduling
export const runScheduling = () => api.post('/scheduling/run');
export const getGanttData = () => api.get('/scheduling/gantt');
export const getResourceLoad = (startDate, endDate) =>
  api.get('/scheduling/load', { params: { startDate, endDate } });
export const runWhatIf = (resourceId) => api.post(`/scheduling/whatif/${resourceId}`);

// Resources
export const getResources = () => api.get('/resources');
export const createResource = (data) => api.post('/resources', data);
export const updateResource = (id, data) => api.put(`/resources/${id}`, data);

// Orders
export const getOrders = () => api.get('/orders');
export const createOrder = (data) => api.post('/orders', data);
export const updateOrder = (id, data) => api.put(`/orders/${id}`, data);
export const deleteOrder = (id) => api.delete(`/orders/${id}`);
export const updatePriority = (id, priority) => api.patch(`/orders/${id}/priority`, { priority });

// Work Orders
export const getWorkOrders = () => api.get('/workorders');
export const rescheduleWorkOrder = (id, data) => api.patch(`/workorders/${id}/reschedule`, data);

// BOM & Inventory
export const getBom = () => api.get('/bom');
export const getInventory = () => api.get('/inventory');

export default api;
