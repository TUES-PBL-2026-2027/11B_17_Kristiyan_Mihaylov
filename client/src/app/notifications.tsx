import { Ionicons } from '@expo/vector-icons';
import { useQueryClient } from '@tanstack/react-query';
import { router, useFocusEffect } from 'expo-router';
import { useCallback } from 'react';
import { StyleSheet, View } from 'react-native';
import { notificationService } from '@/api/notification-service';
import type { Notification } from '@/api/types';
import { Card, Empty, Loading, LoadError, Screen, Text } from '@/components/ui';
import { dateTime } from '@/format';
import { notificationInfo } from '@/labels';
import { unreadCountKey, useJobRequest, useNotifications } from '@/queries';
import { colors, fonts, radius } from '@/theme';

export default function Notifications() {
  const queryClient = useQueryClient();
  const { data, error, refetch } = useNotifications();

  useFocusEffect(
    useCallback(() => {
      if (data?.some(({ read }) => !read)) {
        notificationService.markAllAsRead().then(
          () => queryClient.invalidateQueries({ queryKey: unreadCountKey }),
          () => undefined,
        );
      }
    }, [data, queryClient]),
  );

  return (
    <Screen width="narrow" onRefresh={refetch}>
      {error ? (
        <LoadError error={error} onRetry={() => void refetch()} />
      ) : !data ? (
        <Loading />
      ) : data.length === 0 ? (
        <Empty title="Още няма известия" text="Тук ще виждаш нови огледи, цени и ъпдейти." />
      ) : (
        data.map((notification) => <NotificationCard key={notification.id} notification={notification} />)
      )}
    </Screen>
  );
}

function NotificationCard({ notification }: { notification: Notification }) {
  const { type, jobRequestId, jobId, read, createdAt } = notification;
  const { data: request } = useJobRequest(jobRequestId);
  const { icon, title } = notificationInfo[type];
  const open = () =>
    jobId
      ? router.push({ pathname: '/job/[id]', params: { id: jobId } })
      : router.push({ pathname: '/request/[id]', params: { id: jobRequestId } });

  return (
    <Card onPress={open}>
      <View style={styles.row}>
        <View style={styles.icon}>
          <Ionicons name={icon} size={21} color={colors.primary} />
        </View>
        <View style={styles.text}>
          <Text variant="heading">{title}</Text>
          {request ? <Text>{request.title}</Text> : null}
          <Text variant="small">{dateTime(createdAt)}</Text>
        </View>
        {read ? null : <Text style={styles.fresh}>Ново</Text>}
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  text: { flex: 1, gap: 2 },
  icon: {
    width: 46,
    height: 46,
    borderRadius: 14,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primarySoft,
  },
  fresh: {
    paddingHorizontal: 10,
    paddingVertical: 3,
    borderRadius: radius.pill,
    overflow: 'hidden',
    backgroundColor: colors.primary,
    color: colors.surface,
    fontFamily: fonts.bold,
    fontSize: 13,
  },
});
