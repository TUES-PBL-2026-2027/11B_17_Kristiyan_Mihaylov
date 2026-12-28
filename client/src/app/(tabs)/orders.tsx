import { router } from 'expo-router';
import { useState } from 'react';
import { OrderCard } from '@/components/domain';
import { MobileTop } from '@/components/navigation';
import { Button, Empty, Grid, Hero, Loading, LoadError, Screen, Segments } from '@/components/ui';
import { useOrders } from '@/queries';

export default function Orders() {
  const { data, error, refetch } = useOrders();
  const [view, setView] = useState<'active' | 'finished'>('active');
  const active = data?.filter((order) => order.active) ?? [];
  const finished = data?.filter((order) => !order.active) ?? [];
  const visible = view === 'active' ? active : finished;

  return (
    <Screen
      onRefresh={refetch}
      hero={<Hero brand={<MobileTop />} title="Моите поръчки" subtitle="От огледа до оценката, стъпка по стъпка." />}
    >
      {error ? (
        <LoadError error={error} onRetry={() => void refetch()} />
      ) : !data ? (
        <Loading />
      ) : (
        <>
          <Segments
            value={view}
            onChange={setView}
            options={[
              { value: 'active', label: `Активни (${active.length})` },
              { value: 'finished', label: `Приключени (${finished.length})` },
            ]}
          />
          {visible.length === 0 ? (
            view === 'active' ? (
              <Empty title="Нямаш активни поръчки" text="Избери фирма и запази час за оглед.">
                <Button label="Разгледай фирмите" icon="storefront" onPress={() => router.navigate('/companies')} />
              </Empty>
            ) : (
              <Empty title="Още няма приключени" text="Тук остават оценените, отказаните и отменените поръчки." />
            )
          ) : (
            <Grid min={340}>
              {visible.map((order) => (
                <OrderCard key={order.request.id} order={order} />
              ))}
            </Grid>
          )}
        </>
      )}
    </Screen>
  );
}
