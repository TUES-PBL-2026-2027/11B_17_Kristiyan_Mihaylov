import { router } from 'expo-router';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { MyInvitations } from '@/components/invitations';
import { MobileTop } from '@/components/navigation';
import {
  Avatar,
  Badge,
  Button,
  Card,
  Columns,
  Fact,
  Hero,
  Loading,
  LoadError,
  Notice,
  Screen,
  Section,
  Text,
} from '@/components/ui';
import { companyStatusLabels, roleLabels } from '@/labels';
import { useMemberships } from '@/queries';
import { useSession } from '@/session';

export default function Profile() {
  const { user, signOut } = useSession();
  const memberships = useMemberships();
  const [leaving, setLeaving] = useState(false);

  if (!user) {
    return null;
  }
  const name = `${user.firstName} ${user.lastName}`;

  return (
    <Screen
      onRefresh={memberships.refetch}
      hero={
        <Hero brand={<MobileTop />} title={name} subtitle={user.role === 'ADMIN' ? 'Администратор' : 'Твоят профил'} />
      }
    >
      <Columns
        asideFirst
        main={
          <>
            {user.role === 'ADMIN' ? (
              <Section title="Администрация">
                <Card>
                  <Text>Новите фирми стават видими за клиентите чак след твоето одобрение.</Text>
                  <Button
                    label="Фирми за одобрение"
                    icon="shield-checkmark"
                    onPress={() => router.push('/review-companies')}
                  />
                  {user.systemAdmin ? (
                    <Button label="Администратори" kind="quiet" icon="people" onPress={() => router.push('/admins')} />
                  ) : null}
                </Card>
              </Section>
            ) : null}
            <MyInvitations />
            {user.role === 'ADMIN' && !memberships.data?.length ? null : (
              <Section title="Моите фирми">
                {memberships.isError ? (
                  <LoadError error={memberships.error} onRetry={() => void memberships.refetch()} />
                ) : !memberships.data ? (
                  <Loading />
                ) : (
                  memberships.data.map(({ company, role }) => (
                    <Card key={company.id}>
                      <View style={styles.row}>
                        <Avatar name={company.companyName} size={52} square />
                        <View style={styles.fill}>
                          <Text variant="heading">{company.companyName}</Text>
                          <Text variant="small">{roleLabels[role]}</Text>
                        </View>
                      </View>
                      <Badge {...companyStatusLabels[company.status]} />
                      {company.rejectionReason ? <Notice tone="danger">{company.rejectionReason}</Notice> : null}
                    </Card>
                  ))
                )}
                {user.role === 'ADMIN' ? null : (
                  <>
                    <Text>Предлагаш ремонти или сервиз? Регистрирай фирмата си и покани майсторите си.</Text>
                    <Button
                      label="Регистрирай фирма"
                      kind="quiet"
                      icon="business"
                      onPress={() => router.push('/company/new')}
                    />
                  </>
                )}
              </Section>
            )}
          </>
        }
        aside={
          <Card>
            <View style={styles.row}>
              <Avatar name={name} size={60} />
              <View style={styles.fill}>
                <Text variant="heading">{name}</Text>
                <Text variant="small">Фирмите виждат името и телефона ти само когато запазиш оглед.</Text>
              </View>
            </View>
            <Fact icon="mail">{user.email}</Fact>
            <Fact icon="call">{user.phoneNumber}</Fact>
            <Button
              label="Излез от профила"
              kind="quiet"
              icon="log-out-outline"
              loading={leaving}
              onPress={() => {
                setLeaving(true);
                void signOut();
              }}
            />
          </Card>
        }
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 14 },
});
