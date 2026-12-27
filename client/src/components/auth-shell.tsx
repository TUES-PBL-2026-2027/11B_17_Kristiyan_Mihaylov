import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { router } from 'expo-router';
import type { ReactNode } from 'react';
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import type { IconName } from '@/labels';
import { colors, gradients, radius, shadows, useIsWide } from '@/theme';
import { RepairScene } from './art';
import { Brand } from './navigation';
import { Text } from './ui';

const promises: { icon: IconName; text: string }[] = [
  { icon: 'shield-checkmark', text: 'Всяка фирма е прегледана от администратор' },
  { icon: 'pricetag', text: 'Виждаш цената, преди ремонтът да започне' },
  { icon: 'star', text: 'Оценки само от хора със завършен ремонт' },
];

export function AuthShell({
  title,
  subtitle,
  back = true,
  children,
}: {
  title: string;
  subtitle?: string;
  back?: boolean;
  children: ReactNode;
}) {
  const wide = useIsWide();
  const insets = useSafeAreaInsets();
  const heading = (
    <View style={styles.heading}>
      {back ? (
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Назад"
          onPress={() => (router.canGoBack() ? router.back() : router.replace('/login'))}
          style={styles.back}
        >
          <Ionicons name="arrow-back" size={21} color={colors.primary} />
        </Pressable>
      ) : null}
      <Text variant="title" accessibilityRole="header">
        {title}
      </Text>
      {subtitle ? <Text style={{ color: colors.muted }}>{subtitle}</Text> : null}
    </View>
  );

  if (wide) {
    return (
      <View style={styles.split}>
        <LinearGradient colors={gradients.hero} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={styles.panel}>
          <Brand inverted />
          <View style={styles.panelMain}>
            <RepairScene width={440} />
            <Text variant="display" style={styles.headline}>
              Майсторът идва, когато ти е удобно.
            </Text>
            {promises.map(({ icon, text }) => (
              <View key={text} style={styles.promise}>
                <View style={styles.promiseIcon}>
                  <Ionicons name={icon} size={18} color={colors.surface} />
                </View>
                <Text style={{ color: colors.onDark }}>{text}</Text>
              </View>
            ))}
          </View>
        </LinearGradient>
        <ScrollView style={styles.formSide} contentContainerStyle={styles.formSideContent}>
          <View style={styles.form}>
            {heading}
            {children}
          </View>
        </ScrollView>
      </View>
    );
  }

  return (
    <KeyboardAvoidingView style={styles.fill} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScrollView
        style={{ backgroundColor: colors.background }}
        contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}
        keyboardShouldPersistTaps="handled"
      >
        <LinearGradient
          colors={gradients.hero}
          start={{ x: 0, y: 0 }}
          end={{ x: 1, y: 1 }}
          style={[styles.mobileHero, { paddingTop: insets.top + 20 }]}
        >
          <Brand inverted />
          {back ? null : (
            <>
              <Text variant="display" style={styles.headline}>
                Майсторът идва, когато ти е удобно.
              </Text>
              <View style={styles.scene}>
                <RepairScene width={330} />
              </View>
            </>
          )}
        </LinearGradient>
        <View style={styles.mobileCard}>
          {heading}
          {children}
        </View>
        {back ? null : (
          <View style={styles.mobilePromises}>
            {promises.map(({ icon, text }) => (
              <View key={text} style={styles.promise}>
                <View style={[styles.promiseIcon, { backgroundColor: colors.primarySoft }]}>
                  <Ionicons name={icon} size={18} color={colors.primary} />
                </View>
                <Text style={styles.fill}>{text}</Text>
              </View>
            ))}
          </View>
        )}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  split: { flex: 1, flexDirection: 'row' },
  panel: { flex: 1, padding: 40, overflow: 'hidden' },
  panelMain: { flex: 1, justifyContent: 'center', gap: 16, maxWidth: 470, alignSelf: 'center' },
  headline: { color: colors.surface },
  promise: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  promiseIcon: {
    width: 36,
    height: 36,
    borderRadius: 11,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255, 255, 255, 0.16)',
  },
  formSide: { flex: 1, backgroundColor: colors.surface },
  formSideContent: { flexGrow: 1, justifyContent: 'center', padding: 40 },
  form: { width: '100%', maxWidth: 420, alignSelf: 'center', gap: 18 },
  heading: { gap: 6 },
  back: {
    width: 44,
    height: 44,
    marginBottom: 8,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primarySoft,
  },
  mobileHero: { paddingHorizontal: 20, paddingBottom: 70, gap: 16 },
  scene: { alignItems: 'center' },
  mobileCard: {
    marginTop: -48,
    marginHorizontal: 16,
    padding: 20,
    gap: 18,
    borderRadius: radius.large + 4,
    backgroundColor: colors.surface,
    boxShadow: shadows.raised,
  },
  mobilePromises: { paddingHorizontal: 24, paddingTop: 28, gap: 14 },
});
