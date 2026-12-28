import { request } from './http';
import type { Notification } from './types';

export const notificationService = {
  mine: () => request<Notification[]>('GET', '/notifications'),
  unreadCount: async () => (await request<{ count: number }>('GET', '/notifications/unread-count')).count,
  markAllAsRead: () => request<void>('POST', '/notifications/read-all'),
};
