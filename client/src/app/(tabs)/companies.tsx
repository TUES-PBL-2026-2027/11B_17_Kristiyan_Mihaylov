import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { ScrollView, StyleSheet, View } from 'react-native';
import { CompanyCard } from '@/components/domain';
import { MobileTop } from '@/components/navigation';
import { Card, Chip, Empty, Field, Grid, Hero, Loading, LoadError, Screen, Text } from '@/components/ui';
import { companyCount } from '@/format';
import { serviceInfo, services } from '@/labels';
import { useCompanies, useRatings } from '@/queries';
import { useIsWide } from '@/theme';

type Filters = { service?: string; name?: string };

export default function CompaniesScreen() {
  const params = useLocalSearchParams<Filters>();
  return <Companies key={`${params.service}-${params.name}`} initial={params} />;
}

function Companies({ initial }: { initial: Filters }) {
  const wide = useIsWide();
  const [serviceType, setServiceType] = useState(() => services.find(({ type }) => type === initial.service)?.type);
  const [name, setName] = useState(initial.name ?? '');
  const [city, setCity] = useState<string>();
  const [byRating, setByRating] = useState(false);
  const companies = useCompanies(serviceType);
  const ratings = useRatings(byRating ? (companies.data ?? []).map(({ id }) => id) : []);
  const cities = [...new Set(companies.data?.map((company) => company.city.trim()))].sort((a, b) =>
    a.localeCompare(b, 'bg'),
  );
  const activeCity = city && cities.includes(city) ? city : undefined;
  const query = name.trim().toLocaleLowerCase('bg');
  const visible = (companies.data ?? []).filter(
    (company) =>
      (!activeCity || company.city.trim() === activeCity) &&
      company.companyName.toLocaleLowerCase('bg').includes(query),
  );
  if (byRating) {
    visible.sort((a, b) => (ratings.get(b.id)?.averageRating ?? 0) - (ratings.get(a.id)?.averageRating ?? 0));
  } else {
    visible.sort((a, b) => a.companyName.localeCompare(b.companyName, 'bg'));
  }

  const serviceChips = [
    <Chip key="all" label="Всички" icon="apps" selected={!serviceType} onPress={() => setServiceType(undefined)} />,
    ...services.map((service) => (
      <Chip
        key={service.type}
        label={service.label}
        icon={service.icon}
        selected={service.type === serviceType}
        onPress={() => setServiceType(service.type)}
      />
    )),
  ];

  return (
    <Screen
      overlap
      onRefresh={companies.refetch}
      hero={
        <Hero
          brand={<MobileTop />}
          overlap
          title={serviceType ? `Фирми за: ${serviceInfo(serviceType).label}` : 'Всички фирми'}
          subtitle="Всяка фирма тук е прегледана и одобрена от администратор."
        />
      }
    >
      <Card>
        <Field label="Име на фирма" icon="search" value={name} onChangeText={setName} placeholder="Търси по име" />
        {wide ? (
          <View style={styles.wrap}>{serviceChips}</View>
        ) : (
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            style={styles.bleed}
            contentContainerStyle={styles.chips}
          >
            {serviceChips}
          </ScrollView>
        )}
        {cities.length > 1 ? (
          <>
            <Text variant="strong">Град</Text>
            <View style={styles.wrap}>
              <Chip label="Навсякъде" selected={!activeCity} onPress={() => setCity(undefined)} />
              {cities.map((option) => (
                <Chip key={option} label={option} selected={option === activeCity} onPress={() => setCity(option)} />
              ))}
            </View>
          </>
        ) : null}
      </Card>

      {companies.isError ? (
        <LoadError error={companies.error} onRetry={() => void companies.refetch()} />
      ) : !companies.data ? (
        <Loading />
      ) : visible.length === 0 ? (
        <Empty title="Няма такива фирми" text="Махни някой от филтрите или опитай с друго име." />
      ) : (
        <View style={styles.results}>
          <View style={styles.toolbar}>
            <Text variant="section">{companyCount(visible.length)}</Text>
            <View style={styles.wrap}>
              <Chip label="По име" selected={!byRating} onPress={() => setByRating(false)} />
              <Chip label="По оценка" icon="star" selected={byRating} onPress={() => setByRating(true)} />
            </View>
          </View>
          <Grid min={290}>
            {visible.map((company) => (
              <CompanyCard key={company.id} company={company} />
            ))}
          </Grid>
        </View>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  bleed: { marginHorizontal: -18 },
  chips: { gap: 8, paddingHorizontal: 18 },
  results: { gap: 16 },
  toolbar: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
});
