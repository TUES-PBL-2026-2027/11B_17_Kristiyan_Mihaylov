import * as SecureStore from 'expo-secure-store';

const KEY = 'trustage.refreshToken';

export const tokenStorage = {
  read: () => SecureStore.getItemAsync(KEY),
  write: (token: string) => SecureStore.setItemAsync(KEY, token),
  clear: () => SecureStore.deleteItemAsync(KEY),
  exclusive: <T>(task: () => Promise<T>) => task(),
};
