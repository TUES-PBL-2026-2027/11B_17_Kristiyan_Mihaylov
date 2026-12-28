import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { router } from 'expo-router';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { RepairScene } from '@/components/art';
import { CompanyCard, OrderCard, ServiceTile } from '@/components/domain';
import { MyInvitations } from '@/components/invitations';
import { MobileTop, useMemberRoles } from '@/components/navigation';
import { Button, Card, Field, Grid, Hero, Loading, LoadError, Screen, Section, Text, TextLink } from '@/components/ui';
import { services, type IconName } from '@/labels';
import { useCompanies, useOrders } from '@/queries';
import { useSession } from '@/session';
import { colors, gradients, radius, useIsWide } from '@/theme';

const process: { icon: IconName; title: string; text: string }[] = [
  { icon: 'calendar', title: 'Запазваш оглед', text: 'Избираш фирма, майстор, ден и час.' },
  { icon: 'pricetag', title: 'Получаваш цена', text: 'След огледа фирмата ти праща точна цена и срок.' },
  { icon: 'hammer', title: 'Ремонтът тръгва', text: 'Започва само ако приемеш. Следиш докъде е стигнал.' },
  { icon: 'star', title: 'Оценяваш', text: 'Оценката ти помага на следващия клиент.' },
];

export default function Home() {
  const { user } = useSession();
  const wide = useIsWide();
  const { isManager, isWorker } = useMemberRoles();
  const [name, setName] = useState('');
  const companies = useCompanies();
  const orders = useOrders();
  const current = orders.data?.filter(({ active }) => active).slice(0, 2) ?? [];
  const searchCompanies = () => router.navigate({ pathname: '/companies', params: { name: name.trim() } });

  return (
    <Screen
      overlap
      onRefresh={() => Promise.all([companies.refetch(), orders.refetch()])}
      hero={
        <Hero
          overlap
          title={`Какво ще оправяме, ${user?.firstName ?? ''}?`}
          subtitle="Проверени фирми, цена преди ремонта и оценки само от истински клиенти."
          art={
            <View style={styles.art}>
              <RepairScene width={wide ? 460 : 320} />
            </View>
          }
          brand={<MobileTop />}
        />
      }
    >
      <Card>
        <View style={wide ? styles.searchRow : styles.searchColumn}>
          <View style={wide && styles.fill}>
            <Field
              label="Търси фирма"
              icon="search"
              value={name}
              onChangeText={setName}
              placeholder="Име на фирма"
              returnKeyType="search"
              onSubmitEditing={searchCompanies}
            />
          </View>
          <Button label="Покажи фирмите" icon="search" onPress={searchCompanies} />
          {user?.role === 'ADMIN' ? null : (
            <Button label="Виж свободните часове" kind="quiet" icon="time" onPress={() => router.push('/available')} />
          )}
        </View>
      </Card>

      <MyInvitations />

      {current.length > 0 ? (
        <Section
          title="В момента"
          action={<TextLink label="Всички поръчки" onPress={() => router.navigate('/orders')} />}
        >
          <Grid min={340}>
            {current.map((order) => (
              <OrderCard key={order.request.id} order={order} />
            ))}
          </Grid>
        </Section>
      ) : null}

      <Section title="Избери услуга">
        <Grid min={wide ? 190 : 150}>
          {services.map(({ type }) => (
            <ServiceTile key={type} type={type} />
          ))}
        </Grid>
      </Section>

      <Section
        title="Фирми в Trustage"
        action={<TextLink label="Виж всички" onPress={() => router.navigate('/companies')} />}
      >
        {companies.isError ? (
          <LoadError error={companies.error} onRetry={() => void companies.refetch()} />
        ) : !companies.data ? (
          <Loading />
        ) : companies.data.length === 0 ? (
          <Text>Още няма одобрени фирми.</Text>
        ) : (
          <Grid min={280}>
            {companies.data.slice(0, 6).map((company) => (
              <CompanyCard key={company.id} company={company} />
            ))}
          </Grid>
        )}
      </Section>

      <Section title="Как работи">
        <View style={[styles.process, wide && styles.processRow]}>
          {process.map(({ icon, title, text }, index) => (
            <View key={title} style={[styles.processStep, wide && styles.processStepWide]}>
              <View style={styles.processNumber}>
                <Ionicons name={icon} size={20} color={colors.primary} />
                <View style={styles.processIndex}>
                  <Text style={styles.processIndexText}>{index + 1}</Text>
                </View>
              </View>
              <View style={[styles.processText, !wide && styles.fill]}>
                <Text variant="heading">{title}</Text>
                <Text style={{ color: colors.muted }}>{text}</Text>
              </View>
            </View>
          ))}
        </View>
      </Section>

      {isManager || isWorker || user?.role === 'ADMIN' ? null : (
        <LinearGradient
          colors={gradients.night}
          start={{ x: 0, y: 0 }}
          end={{ x: 1, y: 1 }}
          style={[styles.banner, wide && styles.bannerWide]}
        >
          <View style={[styles.bannerText, wide && styles.fill]}>
            <Text variant="title" style={{ color: colors.surface }}>
              Имаш фирма за ремонти?
            </Text>
            <Text style={{ color: colors.onDark }}>
              Регистрирай я, покани майсторите си и приемай огледи направо в приложението.
            </Text>
          </View>
          <Button label="Регистрирай фирма" kind="white" icon="business" onPress={() => router.push('/company/new')} />
        </LinearGradient>
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  art: { alignItems: 'center' },
  searchColumn: { gap: 12 },
  searchRow: { flexDirection: 'row', alignItems: 'flex-end', gap: 12 },
  process: {
    padding: 20,
    gap: 20,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
  },
  processRow: { flexDirection: 'row', gap: 28, padding: 28 },
  processStep: { flexDirection: 'row', gap: 16 },
  processStepWide: { flex: 1, flexDirection: 'column' },
  processNumber: {
    width: 52,
    height: 52,
    borderRadius: 16,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.primarySoft,
  },
  processIndex: {
    position: 'absolute',
    top: -7,
    right: -7,
    width: 24,
    height: 24,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.surface,
    backgroundColor: colors.primary,
  },
  processIndexText: { color: colors.surface, fontFamily: 'Manrope_800ExtraBold', fontSize: 11, lineHeight: 15 },
  processText: { gap: 3 },
  banner: { padding: 24, gap: 18, borderRadius: radius.large + 4 },
  bannerWide: { flexDirection: 'row', alignItems: 'center', padding: 36 },
  bannerText: { gap: 6 },
});
