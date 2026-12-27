const KEY = 'trustage.refreshToken';

export const tokenStorage = {
  read: async () => localStorage.getItem(KEY),
  write: async (token: string) => localStorage.setItem(KEY, token),
  clear: async () => localStorage.removeItem(KEY),
  exclusive: async <T>(task: () => Promise<T>): Promise<T> =>
    navigator.locks ? await navigator.locks.request(KEY, task) : task(),
};
