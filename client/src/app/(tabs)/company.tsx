import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { fieldError } from '@/api/errors';
import { companyService, type CompanyUpdate } from '@/api/company-service';
import type { Company, CompanyRole } from '@/api/types';
import { cleaned, CompanyFields } from '@/components/company-form';
import { JobCard, OnTimeUpdates, Rating, RequestCard } from '@/components/domain';
import { MobileTop } from '@/components/navigation';
import {
  Avatar,
  Badge,
  Button,
  Card,
  Chip,
  Columns,
  ConfirmButton,
  Empty,
  ErrorNotice,
  Field,
  Grid,
  Hero,
  IconTile,
  Loading,
  LoadError,
  Notice,
  Screen,
  Section,
  Segments,
  Text,
} from '@/components/ui';
import { companyStatusLabels, roleLabels, serviceLabel, type IconName } from '@/labels';
import {
  useAction,
  useCompanyInvitations,
  useCompanyJobs,
  useCompanyMembers,
  useCompanyRequests,
  useCompanyWorkers,
  useMemberships,
  type Membership,
} from '@/queries';
import { colors, radius, shadows } from '@/theme';
import { useQueryClient } from '@tanstack/react-query';

type CompanyView = 'requests' | 'jobs' | 'team' | 'details';

export default function CompanyTab() {
  const queryClient = useQueryClient();
  const { data: memberships } = useMemberships();
  const managed = memberships?.filter(({ role }) => role !== 'WORKER') ?? [];
  const [selectedId, setSelectedId] = useState<number>();
  const [view, setView] = useState<CompanyView>('requests');
  const membership = managed.find(({ company }) => company.id === selectedId) ?? managed[0];

  if (!membership) {
    return <Loading />;
  }
  const { company, role } = membership;

  return (
    <Screen
      onRefresh={() => queryClient.invalidateQueries()}
      hero={
        <Hero
          brand={<MobileTop />}
          title={company.companyName}
          subtitle={`${serviceLabel(company.serviceType)}, ${company.city}`}
        >
          {company.status === 'APPROVED' ? (
            <>
              <Rating companyId={company.id} onDark />
              <OnTimeUpdates companyId={company.id} onDark />
            </>
          ) : (
            <Badge {...companyStatusLabels[company.status]} />
          )}
        </Hero>
      }
    >
      {managed.length > 1 ? (
        <View style={styles.wrap}>
          {managed.map(({ company: option }) => (
            <Chip
              key={option.id}
              label={option.companyName}
              selected={option.id === company.id}
              onPress={() => setSelectedId(option.id)}
            />
          ))}
        </View>
      ) : null}
      {company.status === 'PENDING' ? (
        <Notice tone="progress">
          Фирмата чака преглед. След одобрение ще можеш да добавиш екип и да приемаш огледи.
        </Notice>
      ) : company.status === 'APPROVED' ? (
        <>
          <Overview companyId={company.id} />
          <Segments
            value={view}
            onChange={setView}
            options={[
              { value: 'requests', label: 'Заявки' },
              { value: 'jobs', label: 'Обекти' },
              { value: 'team', label: 'Екип' },
              { value: 'details', label: 'Данни' },
            ]}
          />
          {view === 'requests' ? <Requests key={company.id} companyId={company.id} /> : null}
          {view === 'jobs' ? <Jobs key={company.id} companyId={company.id} /> : null}
          {view === 'team' ? <Team key={company.id} membership={membership} /> : null}
          {view === 'details' ? <Details key={company.id} company={company} editable={role === 'OWNER'} /> : null}
        </>
      ) : (
        <Notice tone="danger">{company.rejectionReason ?? 'Фирмата е спряна.'}</Notice>
      )}
    </Screen>
  );
}

function Overview({ companyId }: { companyId: number }) {
  const requests = useCompanyRequests(companyId);
  const jobs = useCompanyJobs(companyId);
  const workers = useCompanyWorkers(companyId);
  const stats: { icon: IconName; label: string; value?: number }[] = [
    {
      icon: 'calendar',
      label: 'Отворени заявки',
      value: requests.data?.filter(({ status }) => status === 'OPEN').length,
    },
    {
      icon: 'hammer',
      label: 'Активни обекти',
      value: jobs.data?.filter(({ status }) => status === 'SCHEDULED' || status === 'IN_PROGRESS').length,
    },
    { icon: 'people', label: 'Майстори', value: workers.data?.workers.length },
  ];
  return (
    <View style={styles.stats}>
      {stats.map(({ icon, label, value }) => (
        <View key={label} style={styles.stat}>
          <IconTile icon={icon} size={38} />
          <Text variant="title">{value ?? '–'}</Text>
          <Text variant="small">{label}</Text>
        </View>
      ))}
    </View>
  );
}

function Requests({ companyId }: { companyId: number }) {
  const { data, error, refetch } = useCompanyRequests(companyId);
  if (error) {
    return <LoadError error={error} onRetry={() => void refetch()} />;
  }
  if (!data) {
    return <Loading />;
  }
  if (data.length === 0) {
    return <Empty title="Още няма заявки" text="Клиентите те намират, когато в екипа има поне един майстор." />;
  }
  return (
    <Grid min={340}>
      {data.map((request) => (
        <RequestCard key={request.id} request={request} />
      ))}
    </Grid>
  );
}

function Jobs({ companyId }: { companyId: number }) {
  const { data, error, refetch } = useCompanyJobs(companyId);
  if (error) {
    return <LoadError error={error} onRetry={() => void refetch()} />;
  }
  if (!data) {
    return <Loading />;
  }
  if (data.length === 0) {
    return <Empty title="Още няма обекти" text="Обектът се създава, когато клиент приеме цената." />;
  }
  return (
    <Grid min={340}>
      {data.map((job) => (
        <JobCard key={job.id} job={job} />
      ))}
    </Grid>
  );
}

function Team({ membership: { company, role: myRole } }: { membership: Membership }) {
  const { data, error, refetch } = useCompanyMembers(company.id);
  const [email, setEmail] = useState('');
  const [role, setRole] = useState<CompanyRole>('WORKER');
  const invitations = useCompanyInvitations(company.id);
  const invite = useAction(
    () => companyService.invite(company.id, { email: email.trim(), role }),
    () => setEmail(''),
  );
  const withdraw = useAction((id: number) => companyService.withdrawInvitation(company.id, id));
  const remove = useAction((userId: number) => companyService.removeMember(company.id, userId));

  return (
    <Columns
      aside={
        <Section title="Покани човек">
          <Card>
            <Field
              label="Имейл"
              icon="mail"
              value={email}
              onChangeText={setEmail}
              autoCapitalize="none"
              keyboardType="email-address"
              hint="Човекът трябва да има потвърден профил. Влиза в екипа, след като приеме поканата."
              error={fieldError(invite.error, 'email')}
            />
            {myRole === 'OWNER' ? (
              <View style={styles.wrap}>
                <Chip label="Майстор" selected={role === 'WORKER'} onPress={() => setRole('WORKER')} />
                <Chip label="Мениджър" selected={role === 'MANAGER'} onPress={() => setRole('MANAGER')} />
              </View>
            ) : null}
            <ErrorNotice error={invite.error} />
            {invite.isSuccess ? <Notice tone="primary">Поканата е изпратена.</Notice> : null}
            <Button
              label="Изпрати покана"
              icon="mail"
              onPress={() => invite.mutate()}
              loading={invite.isPending}
              disabled={!email.trim()}
            />
          </Card>
        </Section>
      }
      asideFirst
      main={
        <>
          {invitations.data?.length ? (
            <Section title="Чакат отговор">
              <ErrorNotice error={withdraw.error} />
              {invitations.data.map((invitation) => (
                <Card key={invitation.id}>
                  <View style={styles.member}>
                    <Avatar name={invitation.displayName} size={46} />
                    <View>
                      <Text variant="heading">{invitation.displayName}</Text>
                      <Text variant="small">{roleLabels[invitation.role]}</Text>
                    </View>
                  </View>
                  {invitation.role === 'WORKER' || myRole === 'OWNER' ? (
                    <ConfirmButton
                      label="Оттегли поканата"
                      question={`Да оттеглим ли поканата към ${invitation.displayName}?`}
                      confirmLabel="Оттегли"
                      onConfirm={() => withdraw.mutate(invitation.id)}
                      loading={withdraw.isPending && withdraw.variables === invitation.id}
                    />
                  ) : null}
                </Card>
              ))}
            </Section>
          ) : null}
          <Section title="Екип">
            <ErrorNotice error={remove.error} />
            {error ? (
              <LoadError error={error} onRetry={() => void refetch()} />
            ) : !data ? (
              <Loading />
            ) : (
              data.map((member) => {
                const removable = member.role === 'WORKER' || (myRole === 'OWNER' && member.role === 'MANAGER');
                return (
                  <Card key={member.id}>
                    <View style={styles.member}>
                      <Avatar name={member.displayName ?? roleLabels[member.role]} size={46} />
                      <View>
                        <Text variant="heading">{member.displayName ?? roleLabels[member.role]}</Text>
                        {member.displayName ? <Text variant="small">{roleLabels[member.role]}</Text> : null}
                      </View>
                    </View>
                    {removable ? (
                      <ConfirmButton
                        label="Премахни"
                        question={`Да премахнем ли ${member.displayName ?? 'този човек'} от фирмата?`}
                        confirmLabel="Премахни"
                        onConfirm={() => remove.mutate(member.userId)}
                        loading={remove.isPending}
                      />
                    ) : null}
                  </Card>
                );
              })
            )}
          </Section>
        </>
      }
    />
  );
}

function Details({ company, editable }: { company: Company; editable: boolean }) {
  const [form, setForm] = useState<CompanyUpdate>({
    serviceType: company.serviceType,
    description: company.description ?? '',
    phoneNumber: company.phoneNumber,
    city: company.city,
  });
  const save = useAction(() => companyService.update(company.id, cleaned(form)));

  if (!editable) {
    return <Notice>Само собственикът може да променя данните на фирмата.</Notice>;
  }
  return (
    <Card>
      <CompanyFields value={form} onChange={setForm} error={save.error} />
      <ErrorNotice error={save.error} />
      {save.isSuccess ? <Notice tone="primary">Промените са запазени.</Notice> : null}
      <Button label="Запази промените" onPress={() => save.mutate()} loading={save.isPending} />
    </Card>
  );
}

const styles = StyleSheet.create({
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  stats: { flexDirection: 'row', gap: 10 },
  stat: {
    flex: 1,
    padding: 14,
    gap: 6,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  member: { flexDirection: 'row', alignItems: 'center', gap: 12 },
});
