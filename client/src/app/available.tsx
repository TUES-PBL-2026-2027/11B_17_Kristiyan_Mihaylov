import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import type { ServiceType } from '@/api/types';
import { useInspectionTime, WorkerChoice } from '@/components/booking';
import { Rating, ServicePicker } from '@/components/domain';
import { DayPicker, TimePicker } from '@/components/pickers';
import {
  Avatar,
  Button,
  Card,
  Columns,
  Empty,
  Field,
  Loading,
  LoadError,
  Screen,
  Section,
  Text,
  TextLink,
} from '@/components/ui';
import { dateTime } from '@/format';
import { isMember, useAvailableCompanies, useMemberships } from '@/queries';
import { router } from 'expo-router';

type Search = { serviceType: ServiceType; city: string; inspectionAt: string };

export default function Available() {
  const [serviceType, setServiceType] = useState<ServiceType>('PLUMBING');
  const [city, setCity] = useState('');
  const { day, setDay, time, setTime, inspectionAt, error } = useInspectionTime();
  const [search, setSearch] = useState<Search | null>(null);
  const [submitted, setSubmitted] = useState(false);
  const results = useAvailableCompanies(search);
  const { data: memberships } = useMemberships();
  const companies = results.data?.filter(({ companyId }) => !isMember(memberships, companyId)) ?? [];

  const submit = () => {
    setSubmitted(true);
    if (inspectionAt) {
      setSearch({ serviceType, city: city.trim(), inspectionAt });
    }
  };

  const form = (
    <Card>
      <Text variant="heading">Каква услуга ти трябва?</Text>
      <ServicePicker value={serviceType} onChange={setServiceType} />
      <Field label="Град" icon="location" value={city} onChangeText={setCity} placeholder="Всички градове" />
      <Text variant="heading">Кога да дойде майсторът?</Text>
      <DayPicker value={day} onChange={setDay} />
      <TimePicker value={time} onChange={setTime} error={submitted ? error : undefined} />
      <Button label="Покажи свободни майстори" icon="search" onPress={submit} />
    </Card>
  );

  return (
    <Screen onRefresh={search ? results.refetch : undefined}>
      <Columns
        main={form}
        aside={
          !search ? null : (
            <Section title={`Свободни ${dateTime(search.inspectionAt)}`}>
              {results.isPending ? (
                <Loading />
              ) : results.isError ? (
                <LoadError error={results.error} onRetry={() => void results.refetch()} />
              ) : companies.length === 0 ? (
                <Empty
                  title="Няма свободни майстори"
                  text="Опитай друг час или остави града празен, за да търсиш навсякъде."
                />
              ) : (
                companies.map((company) => (
                  <Card key={company.companyId}>
                    <View style={styles.header}>
                      <Avatar name={company.companyName} size={52} square />
                      <View style={styles.fill}>
                        <Text variant="heading">{company.companyName}</Text>
                        <Text variant="small">{company.city}</Text>
                      </View>
                    </View>
                    <View style={styles.between}>
                      <Rating companyId={company.companyId} />
                      <TextLink
                        label="Виж фирмата"
                        onPress={() => router.push({ pathname: '/company/[id]', params: { id: company.companyId } })}
                      />
                    </View>
                    <WorkerChoice
                      available={company}
                      inspectionAt={search.inspectionAt}
                      city={search.city || company.city}
                    />
                  </Card>
                ))
              )}
            </Section>
          )
        }
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  header: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  between: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
});
