import { Ionicons } from '@expo/vector-icons';
import { router, usePathname, type Href } from 'expo-router';
import { Pressable, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import type { IconName } from '@/labels';
import { useMemberships } from '@/queries';
import { useSession } from '@/session';
import { colors, contentWidth, fonts, radius, useIsWide } from '@/theme';
import { LogoMark } from './art';
import { NotificationBell } from './notification-bell';
import { Avatar, Text } from './ui';

type NavItem = { href: Href; label: string; icon: IconName; activeIcon: IconName };

export function useMemberRoles() {
  const { data, isPending } = useMemberships();
  return {
    isPending,
    isWorker: !!data?.some(({ role }) => role === 'WORKER'),
    isManager: !!data?.some(({ role }) => role !== 'WORKER'),
  };
}

function useNavItems(): NavItem[] {
  const { isWorker, isManager } = useMemberRoles();
  return [
    { href: '/', label: 'Начало', icon: 'home-outline', activeIcon: 'home' },
    { href: '/companies', label: 'Фирми', icon: 'storefront-outline', activeIcon: 'storefront' },
    { href: '/orders', label: 'Поръчки', icon: 'receipt-outline', activeIcon: 'receipt' },
    ...(isWorker
      ? [{ href: '/work', label: 'Работа', icon: 'hammer-outline', activeIcon: 'hammer' } satisfies NavItem]
      : []),
    ...(isManager
      ? [{ href: '/company', label: 'Моята фирма', icon: 'business-outline', activeIcon: 'business' } satisfies NavItem]
      : []),
    { href: '/profile', label: 'Профил', icon: 'person-outline', activeIcon: 'person' },
  ];
}

const goBack = () => (router.canGoBack() ? router.back() : router.replace('/'));

export function Brand({ inverted = false }: { inverted?: boolean }) {
  return (
    <View style={styles.brand}>
      <LogoMark inverted={inverted} />
      <Text style={[styles.brandName, inverted && { color: colors.surface }]}>Trustage</Text>
    </View>
  );
}

export function MobileTop() {
  return (
    <View style={styles.mobileTop}>
      <Brand inverted />
      <NotificationBell inverted />
    </View>
  );
}

export function TopBar() {
  const { user } = useSession();
  const pathname = usePathname();
  const items = useNavItems().filter(({ href }) => href !== '/profile');
  return (
    <View style={styles.topBar}>
      <View style={styles.topBarContent}>
        <Pressable accessibilityRole="link" accessibilityLabel="Trustage, начало" onPress={() => router.navigate('/')}>
          <Brand />
        </Pressable>
        <View style={styles.topLinks}>
          {items.map((item) => {
            const active = pathname === item.href;
            return (
              <Pressable
                key={item.label}
                accessibilityRole="link"
                accessibilityLabel={item.label}
                accessibilityState={{ selected: active }}
                onPress={() => router.navigate(item.href)}
                style={({ pressed, hovered }: { pressed: boolean; hovered?: boolean }) => [
                  styles.topLink,
                  (active || pressed || hovered) && { backgroundColor: colors.primarySoft },
                ]}
              >
                <Text variant="strong" style={{ color: active ? colors.primary : colors.ink }}>
                  {item.label}
                </Text>
              </Pressable>
            );
          })}
        </View>
        {user ? <NotificationBell /> : null}
        {user ? (
          <Pressable
            accessibilityRole="link"
            accessibilityLabel="Профил"
            onPress={() => router.navigate('/profile')}
            style={styles.topProfile}
          >
            <Text variant="strong">{user.firstName}</Text>
            <Avatar name={`${user.firstName} ${user.lastName}`} size={38} />
          </Pressable>
        ) : null}
      </View>
    </View>
  );
}

export function BottomBar() {
  const { bottom } = useSafeAreaInsets();
  const pathname = usePathname();
  return (
    <View style={[styles.bottomBar, { paddingBottom: Math.max(bottom, 8) }]}>
      {useNavItems().map((item) => {
        const active = pathname === item.href;
        const color = active ? colors.primary : colors.muted;
        return (
          <Pressable
            key={item.label}
            accessibilityRole="link"
            accessibilityLabel={item.label}
            accessibilityState={{ selected: active }}
            onPress={() => router.navigate(item.href)}
            style={styles.tab}
          >
            <View style={[styles.tabIcon, active && { backgroundColor: colors.primarySoft }]}>
              <Ionicons name={active ? item.activeIcon : item.icon} size={21} color={color} />
            </View>
            <Text numberOfLines={1} style={[styles.tabLabel, { color }]}>
              {item.label === 'Моята фирма' ? 'Фирмата' : item.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

export function StackHeader({ title }: { title: string }) {
  const { top } = useSafeAreaInsets();
  const wide = useIsWide();
  const back = (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel="Назад"
      onPress={goBack}
      style={[styles.back, wide && styles.backWide]}
    >
      <Ionicons name="arrow-back" size={21} color={wide ? colors.primary : colors.surface} />
    </Pressable>
  );

  if (wide) {
    return (
      <>
        <TopBar />
        <View style={styles.crumb}>
          <View style={styles.crumbContent}>
            {back}
            <Text variant="strong">{title}</Text>
          </View>
        </View>
      </>
    );
  }
  return (
    <View style={[styles.mobileHeader, { paddingTop: top + 8 }]}>
      {back}
      <Text variant="heading" numberOfLines={1} accessibilityRole="header" style={styles.mobileTitle}>
        {title}
      </Text>
      <NotificationBell inverted />
    </View>
  );
}

const styles = StyleSheet.create({
  brand: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  brandName: { fontFamily: fonts.heavy, fontSize: 21, lineHeight: 28, letterSpacing: -0.6, color: colors.deep },
  mobileTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  topBar: { backgroundColor: colors.surface, borderBottomWidth: 1, borderBottomColor: colors.line, zIndex: 2 },
  topBarContent: {
    width: '100%',
    maxWidth: contentWidth.wide,
    minHeight: 72,
    alignSelf: 'center',
    paddingHorizontal: 20,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 36,
  },
  topLinks: { flex: 1, flexDirection: 'row', gap: 4 },
  topLink: { minHeight: 44, justifyContent: 'center', paddingHorizontal: 14, borderRadius: radius.small },
  topProfile: { flexDirection: 'row', alignItems: 'center', gap: 10, minHeight: 44 },
  bottomBar: {
    flexDirection: 'row',
    paddingTop: 8,
    paddingHorizontal: 4,
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.line,
    boxShadow: '0px -8px 24px rgba(19, 86, 224, 0.07)',
  },
  tab: { flex: 1, alignItems: 'center', gap: 3 },
  tabIcon: { width: 52, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center' },
  tabLabel: { fontFamily: fonts.bold, fontSize: 11, lineHeight: 16 },
  back: {
    width: 44,
    height: 44,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255, 255, 255, 0.14)',
  },
  backWide: { backgroundColor: colors.primarySoft },
  crumb: { backgroundColor: colors.background },
  crumbContent: {
    width: '100%',
    maxWidth: contentWidth.wide,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingTop: 20,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  mobileHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingHorizontal: 16,
    paddingBottom: 12,
    backgroundColor: colors.deep,
  },
  mobileTitle: { flex: 1, color: colors.surface },
});
