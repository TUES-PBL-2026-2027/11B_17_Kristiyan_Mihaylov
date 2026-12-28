import { useQuery } from '@tanstack/react-query';
import { LinearGradient } from 'expo-linear-gradient';
import { router, useLocalSearchParams } from 'expo-router';
import { ActivityIndicator, ScrollView, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { ApiError } from '@/api/errors';
import { authService } from '@/api/auth-service';
import { MailScene } from '@/components/art';
import { Brand } from '@/components/navigation';
import { Button, ErrorNotice, Text } from '@/components/ui';
import { useSession } from '@/session';
import { colors, gradients, radius, shadows, useIsWide } from '@/theme';

export default function VerifyEmail() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  const { status } = useSession();
  const wide = useIsWide();
  const insets = useSafeAreaInsets();
  const verification = useQuery({
    queryKey: ['verify-email', token],
    queryFn: async () => {
      await authService.verifyEmail(token!);
      return true;
    },
    enabled: !!token,
    retry: false,
    staleTime: Infinity,
  });
  const invalid = !token || (verification.error instanceof ApiError && verification.error.status === 400);
  const signedIn = status === 'signedIn';
  const leave = () => router.replace(signedIn ? '/' : '/login');

  return (
    <LinearGradient colors={gradients.hero} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={styles.fill}>
      <ScrollView
        contentContainerStyle={[styles.page, { paddingTop: insets.top + 24, paddingBottom: insets.bottom + 32 }]}
      >
        <Brand inverted />
        <View style={styles.main}>
          <MailScene width={wide ? 420 : 320} verified={verification.isSuccess} />
          <View style={styles.card} accessibilityLiveRegion="polite">
            {verification.isSuccess ? (
              <>
                <Text variant="title" accessibilityRole="header" style={styles.center}>
                  Имейлът е потвърден
                </Text>
                <Text style={styles.message}>
                  {signedIn
                    ? 'Профилът ти е готов.'
                    : 'Профилът ти е готов. Влез, за да намериш майстор и да запазиш първия си оглед.'}
                </Text>
                <Button label={signedIn ? 'Към началото' : 'Към вход'} onPress={leave} />
              </>
            ) : invalid ? (
              <>
                <Text variant="title" accessibilityRole="header" style={styles.center}>
                  Линкът не е активен
                </Text>
                <Text style={styles.message}>
                  Изтекъл е или вече е използван. Ако имейлът ти е потвърден, просто влез. Ако не е, при вход ще можеш
                  да поискаш нов линк.
                </Text>
                <Button label={signedIn ? 'Към началото' : 'Към вход'} onPress={leave} />
              </>
            ) : verification.isError ? (
              <>
                <Text variant="title" accessibilityRole="header" style={styles.center}>
                  Не успяхме да потвърдим имейла
                </Text>
                <ErrorNotice error={verification.error} />
                <Button
                  label="Опитай пак"
                  icon="refresh"
                  onPress={() => void verification.refetch()}
                  loading={verification.isFetching}
                />
              </>
            ) : (
              <>
                <Text variant="title" accessibilityRole="header" style={styles.center}>
                  Потвърждаваме имейла
                </Text>
                <ActivityIndicator color={colors.primary} accessibilityLabel="Зарежда се" />
              </>
            )}
          </View>
        </View>
      </ScrollView>
    </LinearGradient>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  page: { flexGrow: 1, paddingHorizontal: 20 },
  main: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 28, paddingVertical: 24 },
  card: {
    width: '100%',
    maxWidth: 460,
    padding: 28,
    gap: 18,
    borderRadius: radius.large + 4,
    backgroundColor: colors.surface,
    boxShadow: shadows.raised,
  },
  center: { textAlign: 'center' },
  message: { color: colors.muted, textAlign: 'center' },
});
