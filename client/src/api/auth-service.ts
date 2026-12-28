import { request } from './http';
import { tokenStorage } from './token-storage';
import type { Admin, AuthResponse, User } from './types';

export type Registration = {
  firstName: string;
  lastName: string;
  phoneNumber: string;
  email: string;
  password: string;
};

export const authService = {
  register: (body: Registration) => request<User>('POST', '/auth/register', { body, anonymous: true }),
  login: (body: { email: string; password: string }) =>
    request<AuthResponse>('POST', '/auth/login', { body, anonymous: true }),
  logout: async () => {
    const refreshToken = await tokenStorage.read();
    if (refreshToken) {
      await request<void>('POST', '/auth/logout', { body: { refreshToken }, anonymous: true });
    }
  },
  verifyEmail: (token: string) =>
    request<void>('GET', `/auth/verify-email?token=${encodeURIComponent(token)}`, { anonymous: true }),
  resendVerification: (email: string) =>
    request<void>('POST', '/auth/resend-verification', { body: { email }, anonymous: true }),
  forgotPassword: (email: string) =>
    request<void>('POST', '/auth/forgot-password', { body: { email }, anonymous: true }),
  resetPassword: (body: { token: string; newPassword: string }) =>
    request<void>('POST', '/auth/reset-password', { body, anonymous: true }),
  admins: () => request<Admin[]>('GET', '/auth/admins'),
  addAdmin: (email: string) => request<Admin>('POST', '/auth/admins', { body: { email } }),
  removeAdmin: (userId: number) => request<void>('DELETE', `/auth/admins/${userId}`),
};
