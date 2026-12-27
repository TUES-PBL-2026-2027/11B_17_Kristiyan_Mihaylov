import Constants from 'expo-constants';
import { Platform } from 'react-native';

function resolveApiUrl(): string {
  const configured = process.env.EXPO_PUBLIC_API_URL;
  if (configured) {
    return configured.replace(/\/+$/, '');
  }
  const devHost = Constants.expoConfig?.hostUri?.split(':')[0];
  if (Platform.OS !== 'web' && devHost) {
    return `http://${devHost}:8080`;
  }
  return 'http://localhost:8080';
}

export const API_URL = `${resolveApiUrl()}/api/v1`;
