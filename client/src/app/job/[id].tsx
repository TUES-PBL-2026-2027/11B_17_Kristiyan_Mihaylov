import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { feedbackService } from '@/api/feedback-service';
import { jobService } from '@/api/job-service';
import type { Job, JobStatus } from '@/api/types';
import { ProgressRail } from '@/components/domain';
import { StarPicker } from '@/components/pickers';
import { Updates } from '@/components/updates';
import {
  Badge,
  Button,
  Card,
  Columns,
  Chip,
  ConfirmButton,
  ErrorNotice,
  Fact,
  Field,
  Loading,
  LoadError,
  Notice,
  PhoneLink,
  Screen,
  Section,
  Text,
} from '@/components/ui';
import { calendarDate, dateTime, price } from '@/format';
import { jobStatusLabels } from '@/labels';
import {
  canManage,
  useAction,
  useCompany,
  useCompanyWorkers,
  useJob,
  useJobUpdates,
  useJobWorkers,
  useMemberships,
  useMyReviews,
} from '@/queries';
import { useSession } from '@/session';

export default function JobScreen() {
  const jobId = Number(useLocalSearchParams<{ id: string }>().id);
  const job = useJob(jobId);

  if (job.isError) {
    return (
      <Screen>
        <LoadError error={job.error} onRetry={() => void job.refetch()} />
      </Screen>
    );
  }
  return job.data ? <JobDetails job={job.data} refresh={job.refetch} /> : <Loading />;
}

function JobDetails({ job, refresh }: { job: Job; refresh: () => Promise<unknown> }) {
  const { user } = useSession();
  const { data: memberships } = useMemberships();
  const company = useCompany(job.companyId);
  const updates = useJobUpdates(job.id);
  const team = useJobWorkers(job.id);
  const isClient = job.clientId === user?.id;
  const isManager = canManage(memberships, job.companyId);
  const isAssigned = !!team.data?.some(({ workerId }) => workerId === user?.id);
  const reviews = useMyReviews(isClient && job.status === 'COMPLETED');
  const review = reviews.data?.find(({ jobId }) => jobId === job.id);
  const active = job.status === 'SCHEDULED' || job.status === 'IN_PROGRESS';

  return (
    <Screen onRefresh={() => Promise.all([refresh(), team.refetch(), updates.refetch()])}>
      <View style={styles.header}>
        <Badge {...jobStatusLabels[job.status]} />
        <Text variant="title">{job.title}</Text>
      </View>
      {job.status !== 'CANCELLED' ? <ProgressRail done={job.status === 'COMPLETED' ? (review ? 4 : 3) : 2} /> : null}
      <Columns
        main={
          <>
            <Card>
              <Text variant="display">{price(job.price)}</Text>
              {company.data ? <Fact icon="business">{company.data.companyName}</Fact> : null}
              <Fact icon="location">{`${job.city}, ${job.address}`}</Fact>
              <Fact icon="flag">{`Срок ${calendarDate(job.deadline)}`}</Fact>
              {job.startedAt ? <Fact icon="play">{`Започнат ${dateTime(job.startedAt)}`}</Fact> : null}
              {job.completedAt ? <Fact icon="checkmark-done">{`Завършен ${dateTime(job.completedAt)}`}</Fact> : null}
            </Card>
            {isClient && job.status === 'COMPLETED' && reviews.data ? (
              review ? (
                <Notice tone="primary">{`Благодарим! Оцени фирмата с ${review.rating} от 5.`}</Notice>
              ) : (
                <ReviewForm jobId={job.id} />
              )
            ) : null}
            <Updates job={job} canPost={active && (isManager || isAssigned)} />
            <Team job={job} editable={isManager && active} />
          </>
        }
        aside={
          <>
            {isClient ? (
              company.data ? (
                <PhoneLink name={company.data.companyName} phone={company.data.phoneNumber} />
              ) : null
            ) : (
              <PhoneLink name={job.clientName} phone={job.clientPhone} />
            )}
            <StatusActions
              job={job}
              canWork={isManager || isAssigned}
              canCancel={isManager || (isClient && job.status === 'SCHEDULED')}
            />
          </>
        }
      />
    </Screen>
  );
}

function StatusActions({ job, canWork, canCancel }: { job: Job; canWork: boolean; canCancel: boolean }) {
  const change = useAction((status: JobStatus) => jobService.changeStatus(job.id, status));
  const next: { status: JobStatus; label: string } | null =
    job.status === 'SCHEDULED'
      ? { status: 'IN_PROGRESS', label: 'Започни работа' }
      : job.status === 'IN_PROGRESS'
        ? { status: 'COMPLETED', label: 'Маркирай като завършен' }
        : null;

  if (!next) {
    return null;
  }
  return (
    <>
      <ErrorNotice error={change.error} />
      {canWork ? (
        <Button
          label={next.label}

          onPress={() => change.mutate(next.status)}
          loading={change.isPending && change.variables === next.status}
          disabled={change.isPending}
        />
      ) : null}
      {canCancel ? (
        <ConfirmButton
          label="Откажи ремонта"
          question="Обектът ще бъде отказан и няма да може да се върне."
          confirmLabel="Откажи"
          onConfirm={() => change.mutate('CANCELLED')}
          loading={change.isPending}
        />
      ) : null}
    </>
  );
}

function Team({ job, editable }: { job: Job; editable: boolean }) {
  const team = useJobWorkers(job.id);
  const workers = useCompanyWorkers(job.companyId);
  const assign = useAction((workerId: number) => jobService.assignWorker(job.id, workerId));
  const remove = useAction((workerId: number) => jobService.removeWorker(job.id, workerId));
  const assigned = new Set(team.data?.map(({ workerId }) => workerId));
  const available = workers.data?.workers.filter(({ userId }) => !assigned.has(userId)) ?? [];
  const nameOf = (workerId: number) =>
    workers.data?.workers.find(({ userId }) => userId === workerId)?.displayName ?? 'Майстор';

  return (
    <Section title="Екип на обекта">
      <ErrorNotice error={team.error ?? assign.error ?? remove.error} />
      {team.data?.length === 0 ? <Text>Още няма назначени майстори.</Text> : null}
      {team.data?.map(({ id, workerId }) => (
        <Card key={id}>
          <Text variant="strong">{nameOf(workerId)}</Text>
          {editable ? (
            <Button
              label="Махни от обекта"
              kind="quiet"
              onPress={() => remove.mutate(workerId)}
              loading={remove.isPending && remove.variables === workerId}
            />
          ) : null}
        </Card>
      ))}
      {editable && available.length > 0 ? (
        <>
          <Text variant="strong">Добави майстор</Text>
          <View style={styles.wrap}>
            {available.map(({ userId, displayName }) => (
              <Chip
                key={userId}
                label={displayName}
                icon="add"
                selected={assign.isPending && assign.variables === userId}
                onPress={() => assign.mutate(userId)}
              />
            ))}
          </View>
        </>
      ) : null}
    </Section>
  );
}

function ReviewForm({ jobId }: { jobId: number }) {
  const [rating, setRating] = useState(0);
  const [comment, setComment] = useState('');
  const send = useAction(() => feedbackService.create({ jobId, rating, comment: comment.trim() || null }));

  return (
    <Section title="Как мина ремонтът?">
      <StarPicker value={rating} onChange={setRating} />
      <Field
        label="Коментар"
        value={comment}
        onChangeText={setComment}
        multiline
        maxLength={1000}
        hint="По желание. Вижда се в профила на фирмата."
      />
      <ErrorNotice error={send.error} />
      <Button label="Оцени фирмата" onPress={() => send.mutate()} loading={send.isPending} disabled={rating === 0} />
    </Section>
  );
}

const styles = StyleSheet.create({
  header: { gap: 10 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
});
