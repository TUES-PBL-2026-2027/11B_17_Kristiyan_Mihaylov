import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { useState, type ReactNode } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Linking,
  Platform,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  Text as NativeText,
  TextInput,
  View,
  type TextInputProps,
  type TextProps,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { errorMessage } from '@/api/errors';
import { initials } from '@/format';
import type { IconName, Tone } from '@/labels';
import { colors, contentWidth, fonts, gradients, radius, shadows, useIsWide } from '@/theme';
import { EmptyScene } from './art';

type Variant = 'display' | 'title' | 'section' | 'heading' | 'body' | 'strong' | 'small';

export function Text({ variant = 'body', style, ...props }: TextProps & { variant?: Variant }) {
  return <NativeText {...props} style={[textStyles[variant], style]} />;
}

type Hovered = { pressed: boolean; hovered?: boolean };

export function Screen({
  children,
  hero,
  overlap = false,
  width = 'wide',
  onRefresh,
}: {
  children: ReactNode;
  hero?: ReactNode;
  overlap?: boolean;
  width?: keyof typeof contentWidth;
  onRefresh?: () => Promise<unknown>;
}) {
  const insets = useSafeAreaInsets();
  const [refreshing, setRefreshing] = useState(false);
  const refresh = async () => {
    setRefreshing(true);
    await onRefresh?.().catch(() => undefined);
    setRefreshing(false);
  };

  return (
    <KeyboardAvoidingView style={styles.fill} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <ScrollView
        style={styles.background}
        contentContainerStyle={{ paddingBottom: insets.bottom + 48 }}
        keyboardShouldPersistTaps="handled"
        refreshControl={
          onRefresh ? (
            <RefreshControl refreshing={refreshing} onRefresh={refresh} tintColor={colors.primary} />
          ) : undefined
        }
      >
        {hero}
        <View style={[styles.content, { maxWidth: contentWidth[width] }, overlap && styles.overlap]}>{children}</View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

export function Hero({
  title,
  subtitle,
  brand,
  children,
  art,
  overlap = false,
  width = 'wide',
}: {
  title: string;
  subtitle?: string;
  brand?: ReactNode;
  children?: ReactNode;
  art?: ReactNode;
  overlap?: boolean;
  width?: keyof typeof contentWidth;
}) {
  const { top } = useSafeAreaInsets();
  const wide = useIsWide();
  return (
    <LinearGradient colors={gradients.hero} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={styles.hero}>
      <View style={styles.heroRingLarge} />
      <View style={styles.heroRingSmall} />
      <View
        style={[
          styles.heroContent,
          {
            maxWidth: contentWidth[width],
            paddingTop: (wide ? 0 : top) + (wide ? 40 : 24),
            paddingBottom: overlap ? 84 : 28,
          },
          wide && !!art && styles.heroRow,
        ]}
      >
        <View style={[styles.heroText, wide && !!art && styles.fill]}>
          {brand && !wide ? <View style={styles.heroBrand}>{brand}</View> : null}
          <Text variant="display" style={styles.onHero} accessibilityRole="header">
            {title}
          </Text>
          {subtitle ? <Text style={styles.heroSubtitle}>{subtitle}</Text> : null}
          {children}
        </View>
        {art}
      </View>
    </LinearGradient>
  );
}

export function Columns({
  main,
  aside,
  asideFirst = false,
}: {
  main: ReactNode;
  aside: ReactNode;
  asideFirst?: boolean;
}) {
  const wide = useIsWide();
  if (!wide) {
    return (
      <View style={styles.stack}>
        {asideFirst ? aside : main}
        {asideFirst ? main : aside}
      </View>
    );
  }
  return (
    <View style={styles.columns}>
      <View style={[styles.stack, styles.main]}>{main}</View>
      <View style={[styles.stack, styles.aside]}>{aside}</View>
    </View>
  );
}

export function Grid({ children, min = 300 }: { children: ReactNode[]; min?: number }) {
  const [width, setWidth] = useState(0);
  const gap = 14;
  const columns = Math.max(1, Math.floor((width + gap) / (min + gap)));
  const itemWidth = Math.floor((width - gap * (columns - 1)) / columns);
  return (
    <View style={[styles.grid, { gap }]} onLayout={({ nativeEvent }) => setWidth(nativeEvent.layout.width)}>
      {width > 0
        ? children.map((child, index) => (
            <View key={index} style={{ width: itemWidth }}>
              {child}
            </View>
          ))
        : null}
    </View>
  );
}

export function Button({
  label,
  onPress,
  kind = 'primary',
  icon,
  loading = false,
  disabled = false,
}: {
  label: string;
  onPress: () => void;
  kind?: 'primary' | 'white' | 'quiet' | 'danger';
  icon?: IconName;
  loading?: boolean;
  disabled?: boolean;
}) {
  const palette = buttonColors[kind];
  const inactive = disabled || loading;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: inactive, busy: loading }}
      disabled={inactive}
      onPress={onPress}
      style={({ pressed, hovered }: Hovered) => [
        styles.button,
        { backgroundColor: pressed || hovered ? palette.pressed : palette.background },
        kind === 'primary' && !disabled && { boxShadow: shadows.button },
        disabled && !loading && styles.disabled,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={palette.text} />
      ) : (
        <>
          {icon ? <Ionicons name={icon} size={19} color={palette.text} /> : null}
          <Text variant="strong" style={{ color: palette.text }}>
            {label}
          </Text>
        </>
      )}
    </Pressable>
  );
}

export function TextLink({ label, onPress }: { label: string; onPress: () => void }) {
  return (
    <Pressable accessibilityRole="link" onPress={onPress} hitSlop={10} style={styles.textLink}>
      <Text variant="strong" style={{ color: colors.primary }}>
        {label}
      </Text>
      <Ionicons name="chevron-forward" size={16} color={colors.primary} />
    </Pressable>
  );
}

export function IconTile({ icon, size = 48 }: { icon: IconName; size?: number }) {
  return (
    <LinearGradient
      colors={gradients.icon}
      start={{ x: 0, y: 0 }}
      end={{ x: 1, y: 1 }}
      style={[styles.iconTile, { width: size, height: size, borderRadius: size * 0.3 }]}
    >
      <Ionicons name={icon} size={size * 0.5} color={colors.surface} />
    </LinearGradient>
  );
}

const avatarColors = ['#1356E0', '#0A2C74', '#3B6FC9', '#0E7FBF', '#4A5FD0'];

export function Avatar({ name, size = 44, square = false }: { name: string; size?: number; square?: boolean }) {
  const shade = [...name].reduce((sum, letter) => sum + letter.charCodeAt(0), 0) % avatarColors.length;
  return (
    <View
      style={[
        styles.avatar,
        {
          width: size,
          height: size,
          borderRadius: square ? size * 0.28 : size / 2,
          backgroundColor: avatarColors[shade],
        },
      ]}
    >
      <Text style={{ color: colors.surface, fontFamily: fonts.heavy, fontSize: size * 0.36, lineHeight: size * 0.5 }}>
        {initials(name)}
      </Text>
    </View>
  );
}

export function ConfirmButton({
  label,
  question,
  confirmLabel,
  onConfirm,
  loading,
}: {
  label: string;
  question: string;
  confirmLabel: string;
  onConfirm: () => void;
  loading?: boolean;
}) {
  const [asking, setAsking] = useState(false);
  if (!asking) {
    return <Button label={label} kind="quiet" onPress={() => setAsking(true)} />;
  }
  return (
    <View style={styles.confirm}>
      <Text variant="strong">{question}</Text>
      <View style={styles.row}>
        <View style={styles.fill}>
          <Button label="Назад" kind="quiet" onPress={() => setAsking(false)} disabled={loading} />
        </View>
        <View style={styles.fill}>
          <Button label={confirmLabel} kind="danger" onPress={onConfirm} loading={loading} />
        </View>
      </View>
    </View>
  );
}

export function Field({
  label,
  hint,
  error,
  icon,
  multiline,
  style,
  ...props
}: TextInputProps & { label: string; hint?: string; error?: string; icon?: IconName }) {
  const [focused, setFocused] = useState(false);
  return (
    <View style={styles.field}>
      <Text variant="strong">{label}</Text>
      <View>
        <TextInput
          {...props}
          accessibilityLabel={label}
          multiline={multiline}
          placeholderTextColor="#6A7A9C"
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
          style={[
            styles.input,
            !!icon && styles.inputWithIcon,
            multiline && styles.multiline,
            focused && styles.inputFocused,
            !!error && styles.inputError,
            style,
          ]}
        />
        {icon ? (
          <View style={styles.inputIcon} pointerEvents="none">
            <Ionicons name={icon} size={20} color={focused ? colors.primary : colors.muted} />
          </View>
        ) : null}
      </View>
      {error ? (
        <Text variant="small" style={{ color: colors.danger }} accessibilityLiveRegion="polite">
          {error}
        </Text>
      ) : hint ? (
        <Text variant="small">{hint}</Text>
      ) : null}
    </View>
  );
}

export function Card({ children, onPress }: { children: ReactNode; onPress?: () => void }) {
  if (!onPress) {
    return <View style={styles.card}>{children}</View>;
  }
  return (
    <Pressable
      accessibilityRole="button"
      onPress={onPress}
      style={({ pressed, hovered }: Hovered) => [styles.card, (pressed || hovered) && styles.cardPressed]}
    >
      {children}
    </Pressable>
  );
}

export function Section({ title, action, children }: { title: string; action?: ReactNode; children: ReactNode }) {
  return (
    <View style={styles.section}>
      <View style={styles.sectionHeader}>
        <Text variant="section" accessibilityRole="header" style={styles.shrink}>
          {title}
        </Text>
        {action}
      </View>
      {children}
    </View>
  );
}

export function Chip({
  label,
  selected,
  onPress,
  icon,
}: {
  label: string;
  selected: boolean;
  onPress: () => void;
  icon?: IconName;
}) {
  const color = selected ? colors.surface : colors.ink;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ selected }}
      onPress={onPress}
      style={[styles.chip, selected && styles.chipSelected]}
    >
      {icon ? <Ionicons name={icon} size={17} color={color} /> : null}
      <Text variant="strong" style={{ color }}>
        {label}
      </Text>
    </Pressable>
  );
}

export function Segments<T extends string>({
  options,
  value,
  onChange,
}: {
  options: { value: T; label: string }[];
  value: T;
  onChange: (value: T) => void;
}) {
  return (
    <View style={styles.segments} accessibilityRole="tablist">
      {options.map((option) => {
        const selected = option.value === value;
        return (
          <Pressable
            key={option.value}
            accessibilityRole="tab"
            accessibilityState={{ selected }}
            onPress={() => onChange(option.value)}
            style={[styles.segment, selected && styles.segmentSelected]}
          >
            <Text variant="strong" numberOfLines={1} style={{ color: selected ? colors.ink : colors.muted }}>
              {option.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export function Badge({ label, tone }: { label: string; tone: Tone }) {
  const palette = toneColors[tone];
  return (
    <View style={[styles.badge, { backgroundColor: palette.background }]}>
      <Text variant="small" style={{ color: palette.text, fontFamily: fonts.bold }}>
        {label}
      </Text>
    </View>
  );
}

export function Notice({ children, tone = 'neutral' }: { children: string; tone?: Tone }) {
  const palette = noticeColors[tone];
  return (
    <View style={[styles.notice, { backgroundColor: palette.background }]} accessibilityLiveRegion="polite">
      <Ionicons name={palette.icon} size={21} color={tone === 'danger' ? colors.danger : colors.primary} />
      <Text style={[styles.fill, { color: palette.text }]}>{children}</Text>
    </View>
  );
}

export function ErrorNotice({ error }: { error: unknown }) {
  return error ? <Notice tone="danger">{errorMessage(error)}</Notice> : null;
}

export function Loading() {
  return (
    <View style={styles.loading}>
      <ActivityIndicator size="large" color={colors.primary} accessibilityLabel="Зарежда се" />
    </View>
  );
}

export function LoadError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <View style={styles.section}>
      <ErrorNotice error={error} />
      <Button label="Опитай пак" kind="quiet" icon="refresh" onPress={onRetry} />
    </View>
  );
}

export function Empty({ title, text, children }: { title: string; text: string; children?: ReactNode }) {
  return (
    <View style={styles.empty}>
      <EmptyScene />
      <Text variant="heading">{title}</Text>
      <Text style={styles.emptyText}>{text}</Text>
      {children}
    </View>
  );
}

export function Fact({ icon, children }: { icon: IconName; children: string }) {
  return (
    <View style={styles.fact}>
      <View style={styles.factIcon}>
        <Ionicons name={icon} size={16} color={colors.primary} />
      </View>
      <Text style={[styles.shrink, styles.factText]}>{children}</Text>
    </View>
  );
}

export function PhoneLink({ name, phone }: { name: string; phone: string }) {
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={`Обади се на ${name}, ${phone}`}
      onPress={() => void Linking.openURL(`tel:${phone}`)}
      style={({ pressed }) => [styles.phone, pressed && styles.cardPressed]}
    >
      <Avatar name={name} />
      <View style={styles.fill}>
        <Text variant="strong">{name}</Text>
        <Text>{phone}</Text>
      </View>
      <View style={styles.callButton}>
        <Ionicons name="call" size={19} color={colors.surface} />
      </View>
    </Pressable>
  );
}

const toneColors: Record<Tone, { background: string; text: string }> = {
  neutral: { background: colors.sunken, text: colors.ink },
  primary: { background: colors.primary, text: colors.surface },
  progress: { background: colors.primarySoft, text: colors.primaryPressed },
  danger: { background: colors.dangerSoft, text: colors.danger },
};

const noticeColors: Record<Tone, { background: string; text: string; icon: IconName }> = {
  neutral: { background: colors.sunken, text: colors.ink, icon: 'information-circle' },
  primary: { background: colors.primarySoft, text: colors.deep, icon: 'checkmark-circle' },
  progress: { background: colors.primarySoft, text: colors.deep, icon: 'time' },
  danger: { background: colors.dangerSoft, text: colors.danger, icon: 'alert-circle' },
};

const buttonColors = {
  primary: { background: colors.primary, pressed: colors.primaryPressed, text: colors.surface },
  white: { background: colors.surface, pressed: colors.sunken, text: colors.primaryPressed },
  quiet: { background: colors.sunken, pressed: '#D6E4FF', text: colors.primaryPressed },
  danger: { background: colors.danger, pressed: '#8F1B23', text: colors.surface },
};

const textStyles = StyleSheet.create({
  display: { fontFamily: fonts.heavy, fontSize: 31, lineHeight: 38, letterSpacing: -0.8, color: colors.ink },
  title: { fontFamily: fonts.heavy, fontSize: 25, lineHeight: 31, letterSpacing: -0.5, color: colors.ink },
  section: { fontFamily: fonts.heavy, fontSize: 21, lineHeight: 28, letterSpacing: -0.4, color: colors.ink },
  heading: { fontFamily: fonts.bold, fontSize: 17, lineHeight: 23, letterSpacing: -0.2, color: colors.ink },
  body: { fontFamily: fonts.medium, fontSize: 15.5, lineHeight: 23, color: colors.ink },
  strong: { fontFamily: fonts.bold, fontSize: 15, lineHeight: 21, color: colors.ink },
  small: { fontFamily: fonts.medium, fontSize: 13, lineHeight: 18, color: colors.muted },
});

const styles = StyleSheet.create({
  fill: { flex: 1 },
  shrink: { flexShrink: 1 },
  background: { flex: 1, backgroundColor: colors.background },
  content: { width: '100%', alignSelf: 'center', paddingHorizontal: 20, paddingTop: 24, gap: 28 },
  overlap: { marginTop: -56, paddingTop: 0 },
  stack: { gap: 24 },
  columns: { flexDirection: 'row', alignItems: 'flex-start', gap: 28 },
  main: { flex: 1, minWidth: 0 },
  aside: { width: 384 },
  grid: { flexDirection: 'row', flexWrap: 'wrap' },
  row: { flexDirection: 'row', gap: 10 },
  hero: { overflow: 'hidden' },
  heroRingLarge: {
    position: 'absolute',
    width: 420,
    height: 420,
    borderRadius: 210,
    borderWidth: 60,
    borderColor: 'rgba(255, 255, 255, 0.05)',
    top: -230,
    right: -120,
  },
  heroRingSmall: {
    position: 'absolute',
    width: 220,
    height: 220,
    borderRadius: 110,
    backgroundColor: 'rgba(255, 255, 255, 0.04)',
    bottom: -120,
    left: -70,
  },
  heroContent: { width: '100%', alignSelf: 'center', paddingHorizontal: 20, gap: 20 },
  heroRow: { flexDirection: 'row', alignItems: 'center', gap: 40 },
  heroText: { gap: 10 },
  heroBrand: { marginBottom: 8 },
  onHero: { color: colors.surface },
  heroSubtitle: { color: colors.onDark, maxWidth: 520 },
  button: {
    minHeight: 50,
    paddingHorizontal: 18,
    paddingVertical: 12,
    borderRadius: radius.medium,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
  },
  disabled: { opacity: 0.45 },
  textLink: { flexDirection: 'row', alignItems: 'center', gap: 2 },
  iconTile: { alignItems: 'center', justifyContent: 'center' },
  avatar: { alignItems: 'center', justifyContent: 'center' },
  confirm: { gap: 12, padding: 16, borderRadius: radius.medium, backgroundColor: colors.dangerSoft },
  field: { gap: 6 },
  input: {
    minHeight: 52,
    paddingHorizontal: 14,
    paddingVertical: 12,
    borderRadius: radius.medium,
    borderWidth: 1.5,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    color: colors.ink,
    fontFamily: fonts.medium,
    fontSize: 16,
    outlineStyle: 'solid',
    outlineWidth: 0,
  },
  inputWithIcon: { paddingLeft: 44 },
  inputIcon: { position: 'absolute', left: 14, top: 16 },
  multiline: { minHeight: 110, textAlignVertical: 'top' },
  inputFocused: { borderColor: colors.primary, boxShadow: '0px 0px 0px 4px rgba(46, 123, 255, 0.16)' },
  inputError: { borderColor: colors.danger },
  card: {
    padding: 18,
    gap: 12,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  cardPressed: { borderColor: colors.sky, boxShadow: shadows.raised },
  section: { gap: 14 },
  sectionHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  chip: {
    minHeight: 44,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    paddingHorizontal: 15,
    borderRadius: radius.pill,
    borderWidth: 1.5,
    borderColor: colors.line,
    backgroundColor: colors.surface,
  },
  chipSelected: { backgroundColor: colors.primary, borderColor: colors.primary },
  segments: { flexDirection: 'row', padding: 4, borderRadius: radius.medium, backgroundColor: '#DCE8FF' },
  segment: {
    flex: 1,
    minHeight: 44,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 4,
    borderRadius: radius.small,
  },
  segmentSelected: { backgroundColor: colors.surface, boxShadow: shadows.card },
  badge: { alignSelf: 'flex-start', paddingHorizontal: 11, paddingVertical: 4, borderRadius: radius.pill },
  notice: { flexDirection: 'row', gap: 10, padding: 14, borderRadius: radius.medium },
  loading: { paddingVertical: 60, alignItems: 'center' },
  empty: { paddingVertical: 28, paddingHorizontal: 20, alignItems: 'center', gap: 8 },
  emptyText: { textAlign: 'center', color: colors.muted, maxWidth: 360 },
  fact: { flexDirection: 'row', gap: 10 },
  factIcon: {
    width: 28,
    height: 28,
    borderRadius: 9,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primarySoft,
  },
  factText: { paddingTop: 2 },
  phone: {
    minHeight: 72,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    padding: 14,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  callButton: {
    width: 42,
    height: 42,
    borderRadius: 21,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primary,
  },
});
