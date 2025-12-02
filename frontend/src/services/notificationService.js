import api from './api.js';

export const fetchUnreadNotifications = async () => {
  const res = await api.get('/notifications/unread');
  return res.data || [];
};

export const fetchAllNotifications = async () => {
  const res = await api.get('/notifications');
  return res.data || [];
};

export const markNotificationRead = async (notificationId) => {
  await api.post(`/notifications/${notificationId}/read`);
};