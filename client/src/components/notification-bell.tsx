import { Ionicons } from '@expo/vector-icons';
import { router } from 'expo-router';
import { Pressable, StyleSheet, View } from 'react-native';
import { useUnreadCount } from '@/queries';
import { colors, fonts } from '@/theme';
import { Text } from './ui';

export function NotificationBell({ inverted = false }: { inverted?: boolean }) {
  const { data: count = 0 } = useUnreadCount();
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={count ? `Известия, ${count} непрочетени` : 'Известия'}
      onPress={() => router.navigate('/notifications')}
      style={[styles.bell, inverted && styles.inverted]}
    >
      <Ionicons
        name={count ? 'notifications' : 'notifications-outline'}
        size={21}
        color={inverted ? colors.surface : colors.primary}
      />
      {count ? (
        <View style={styles.count}>
          <Text style={styles.countText}>{count > 9 ? '9+' : count}</Text>
        </View>
      ) : null}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  bell: {
    width: 44,
    height: 44,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primarySoft,
  },
  inverted: { backgroundColor: 'rgba(255, 255, 255, 0.14)' },
  count: {
    position: 'absolute',
    top: -4,
    right: -4,
    minWidth: 20,
    height: 20,
    paddingHorizontal: 5,
    borderRadius: 10,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.danger,
  },
  countText: { color: colors.surface, fontFamily: fonts.heavy, fontSize: 11, lineHeight: 14 },
});
