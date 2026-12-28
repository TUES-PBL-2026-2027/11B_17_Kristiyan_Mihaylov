import { router } from 'expo-router';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import type { AvailableCompany, Company } from '@/api/types';
import { daysFromToday, isoDate } from '@/format';
import { isMember, useAvailableCompanies, useMemberships } from '@/queries';
import { useSession } from '@/session';
import { DayPicker, TimePicker, toInspectionTime } from './pickers';
import { Button, Card, Chip, ErrorNotice, Loading, Notice, Text } from './ui';

export function useInspectionTime() {
  const [day, setDay] = useState(() => isoDate(daysFromToday(1)));
  const [time, setTime] = useState('10:00');
  const inspection = toInspectionTime(day, time);
  const inFuture = !!inspection && inspection > new Date();
  return {
    day,
    setDay,
    time,
    setTime,
    inspectionAt: inFuture ? inspection.toISOString() : null,
    error: inFuture ? undefined : inspection ? 'Този час вече мина. Избери по-късен.' : 'Въведи час като 13:30.',
  };
}

export function WorkerChoice({
  available: { companyId, companyName, availableWorkers: workers },
  inspectionAt,
  city,
}: {
  available: AvailableCompany;
  inspectionAt: string;
  city: string;
}) {
  const [workerId, setWorkerId] = useState<number>();
  const preferred = workers.find(({ userId }) => userId === workerId);
  const selected = preferred ?? workers[0];
  return (
    <View style={styles.choice}>
      <Text variant="strong">{workers.length === 1 ? 'Свободен майстор' : 'Избери свободен майстор'}</Text>
      <View style={styles.wrap}>
        {workers.length > 1 ? (
          <Chip label="Без значение" selected={!preferred} onPress={() => setWorkerId(undefined)} />
        ) : null}
        {workers.map((option) => (
          <Chip
            key={option.userId}
            label={option.displayName}
            icon="person"
            selected={workers.length === 1 || option.userId === preferred?.userId}
            onPress={() => setWorkerId(option.userId)}
          />
        ))}
      </View>
      <Button
        label="Запази час"
        icon="calendar"
        onPress={() =>
          router.push({
            pathname: '/book',
            params: {
              companyId,
              companyName,
              workerId: selected.userId,
              workerName: selected.displayName,
              inspectionAt,
              city,
            },
          })
        }
      />
    </View>
  );
}

export function BookingPanel({ company }: { company: Company }) {
  const { user } = useSession();
  const memberships = useMemberships();

  if (user?.role === 'ADMIN') {
    return <Notice>Администраторите не могат да запазват огледи.</Notice>;
  }
  if (memberships.isPending) {
    return <Loading />;
  }
  if (isMember(memberships.data, company.id)) {
    return <Notice>Работиш в тази фирма, затова не можеш да запазиш оглед при нея.</Notice>;
  }
  return <BookingForm company={company} />;
}

function BookingForm({ company }: { company: Company }) {
  const { day, setDay, time, setTime, inspectionAt, error } = useInspectionTime();
  const results = useAvailableCompanies(
    inspectionAt ? { serviceType: company.serviceType, city: company.city, inspectionAt } : null,
  );
  const available = results.data?.find(({ companyId }) => companyId === company.id);

  return (
    <Card>
      <View>
        <Text variant="heading">Запази оглед</Text>
        <Text variant="small">Майсторът идва на място, после фирмата дава цена.</Text>
      </View>
      <DayPicker value={day} onChange={setDay} />
      <TimePicker value={time} onChange={setTime} error={error} />
      {!inspectionAt ? null : results.isPending ? (
        <Loading />
      ) : results.isError ? (
        <ErrorNotice error={results.error} />
      ) : available ? (
        <WorkerChoice available={available} inspectionAt={inspectionAt} city={company.city} />
      ) : (
        <Notice>Няма свободен майстор в този час. Избери друг.</Notice>
      )}
    </Card>
  );
}

const styles = StyleSheet.create({
  choice: { gap: 12 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
});
