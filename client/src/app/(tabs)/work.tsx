import { useState } from 'react';
import { JobCard, RequestCard } from '@/components/domain';
import { MobileTop } from '@/components/navigation';
import { Empty, Grid, Hero, Loading, LoadError, Screen, Segments } from '@/components/ui';
import { useAssignedJobs, useMyInspections } from '@/queries';

export default function Work() {
  const [chosen, setChosen] = useState<'inspections' | 'jobs'>();
  const inspections = useMyInspections();
  const jobs = useAssignedJobs();
  const hasActiveJob = !!jobs.data?.some(({ status }) => status === 'SCHEDULED' || status === 'IN_PROGRESS');
  const view = chosen ?? (hasActiveJob ? 'jobs' : 'inspections');
  const deciding = !chosen && jobs.isPending;
  const current = view === 'inspections' ? inspections : jobs;

  return (
    <Screen
      onRefresh={() => Promise.all([inspections.refetch(), jobs.refetch()])}
      hero={
        <Hero
          brand={<MobileTop />}
          title="Моята работа"
          subtitle="Огледите, за които са те избрали, и обектите, на които си назначен."
        />
      }
    >
      <Segments
        value={view}
        onChange={setChosen}
        options={[
          { value: 'inspections', label: 'Огледи' },
          { value: 'jobs', label: 'Обекти' },
        ]}
      />
      {current.isError ? (
        <LoadError error={current.error} onRetry={() => void current.refetch()} />
      ) : deciding || !current.data ? (
        <Loading />
      ) : current.data.length === 0 ? (
        view === 'inspections' ? (
          <Empty title="Няма огледи" text="Когато клиент избере теб, огледът ще се появи тук." />
        ) : (
          <Empty title="Няма обекти" text="Обектът се появява, когато клиентът приеме цената." />
        )
      ) : (
        <Grid min={340}>
          {view === 'inspections'
            ? (inspections.data ?? []).map((request) => <RequestCard key={request.id} request={request} />)
            : (jobs.data ?? []).map((job) => <JobCard key={job.id} job={job} />)}
        </Grid>
      )}
    </Screen>
  );
}
