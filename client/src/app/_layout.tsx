import {
  Manrope_500Medium,
  Manrope_600SemiBold,
  Manrope_700Bold,
  Manrope_800ExtraBold,
  useFonts,
} from '@expo-google-fonts/manrope';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useState } from 'react';
import { ActivityIndicator, StyleSheet, View } from 'react-native';
import { LogoMark } from '@/components/art';
import { StackHeader } from '@/components/navigation';
import { Button, Text } from '@/components/ui';
import { shouldRetry } from '@/queries';
import { SessionProvider, useSession } from '@/session';
import { colors } from '@/theme';

export const unstable_settings = { anchor: '(tabs)' };

export default function RootLayout() {
  const [queryClient] = useState(
    () => new QueryClient({ defaultOptions: { queries: { retry: shouldRetry, staleTime: 5000 } } }),
  );
  const [fontsLoaded, fontError] = useFonts({
    Manrope_500Medium,
    Manrope_600SemiBold,
    Manrope_700Bold,
    Manrope_800ExtraBold,
  });

  return (
    <QueryClientProvider client={queryClient}>
      <SessionProvider>
        <StatusBar style="light" />
        {fontsLoaded || fontError ? <Navigation /> : null}
      </SessionProvider>
    </QueryClientProvider>
  );
}

function Navigation() {
  const { status, restore } = useSession();

  if (status === 'loading') {
    return (
      <View style={styles.center}>
        <LogoMark size={76} inverted />
        <ActivityIndicator color={colors.surface} accessibilityLabel="Зарежда се" />
      </View>
    );
  }
  if (status === 'offline') {
    return (
      <View style={styles.center}>
        <LogoMark size={76} inverted />
        <Text variant="title" style={styles.light}>
          Няма връзка
        </Text>
        <Text style={styles.message}>Не успяхме да се свържем със сървъра. Профилът ти е запазен.</Text>
        <Button label="Опитай пак" kind="white" icon="refresh" onPress={() => void restore()} />
      </View>
    );
  }

  return (
    <Stack
      screenOptions={{
        header: ({ options }) => <StackHeader title={options.title ?? ''} />,
        contentStyle: { backgroundColor: colors.background },
      }}
    >
      <Stack.Protected guard={status === 'signedIn'}>
        <Stack.Screen name="(tabs)" options={{ headerShown: false, title: 'Trustage' }} />
        <Stack.Screen name="available" options={{ title: 'Свободни майстори' }} />
        <Stack.Screen name="book" options={{ title: 'Запази оглед' }} />
        <Stack.Screen name="company/[id]" options={{ title: 'Фирма' }} />
        <Stack.Screen name="company/new" options={{ title: 'Нова фирма' }} />
        <Stack.Screen name="request/[id]" options={{ title: 'Заявка' }} />
        <Stack.Screen name="job/[id]" options={{ title: 'Обект' }} />
        <Stack.Screen name="review-companies" options={{ title: 'Фирми за одобрение' }} />
        <Stack.Screen name="notifications" options={{ title: 'Известия' }} />
        <Stack.Screen name="admins" options={{ title: 'Администратори' }} />
      </Stack.Protected>
      <Stack.Protected guard={status === 'signedOut'}>
        <Stack.Screen name="login" options={{ headerShown: false, title: 'Вход' }} />
        <Stack.Screen name="register" options={{ headerShown: false, title: 'Регистрация' }} />
        <Stack.Screen name="forgot-password" options={{ headerShown: false, title: 'Забравена парола' }} />
      </Stack.Protected>
      <Stack.Screen name="reset-password" options={{ headerShown: false, title: 'Нова парола' }} />
      <Stack.Screen name="verify-email" options={{ headerShown: false, title: 'Потвърждаване на имейл' }} />
    </Stack>
  );
}

const styles = StyleSheet.create({
  center: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 16,
    padding: 24,
    backgroundColor: colors.deep,
  },
  light: { color: colors.surface },
  message: { color: colors.onDark, textAlign: 'center', maxWidth: 320 },
});
