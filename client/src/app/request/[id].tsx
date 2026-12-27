import { useQuery } from '@tanstack/react-query';
import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { fieldError } from '@/api/errors';
import { jobService } from '@/api/job-service';
import type { JobRequest, Offer } from '@/api/types';
import { ProgressRail } from '@/components/domain';
import { DayPicker } from '@/components/pickers';
import {
  Badge,
  Button,
  Card,
  Chip,
  Columns,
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
import { calendarDate, dateTime, isoDate, price, updateInterval } from '@/format';
import { requestStatusLabel } from '@/labels';
import {
  canManage,
  useAction,
  useAssignedJobs,
  useCompany,
  useCompanyJobs,
  useCompanyWorkers,
  useJobRequest,
  useMemberships,
  useMyJobs,
} from '@/queries';
import { useSession } from '@/session';

export default function RequestScreen() {
  const requestId = Number(useLocalSearchParams<{ id: string }>().id);
  const request = useJobRequest(requestId);

  if (request.isError) {
    return (
      <Screen>
        <LoadError error={request.error} onRetry={() => void request.refetch()} />
      </Screen>
    );
  }
  return request.data ? <RequestDetails request={request.data} refresh={request.refetch} /> : <Loading />;
}

function RequestDetails({ request, refresh }: { request: JobRequest; refresh: () => Promise<unknown> }) {
  const { user } = useSession();
  const { data: memberships } = useMemberships();
  const isClient = request.clientId === user?.id;
  const isManager = canManage(memberships, request.companyId);
  const company = useCompany(request.companyId);
  const workers = useCompanyWorkers(request.companyId);
  const workerName = workers.data?.workers.find(({ userId }) => userId === request.workerId)?.displayName;
  const offers = useQuery({
    queryKey: ['request-offers', request.id, isClient],
    enabled: isClient || isManager,
    queryFn: async () =>
      isClient
        ? jobService.requestOffers(request.id)
        : (await jobService.companyOffers(request.companyId)).filter(({ jobRequestId }) => jobRequestId === request.id),
  });
  const accepted = request.status === 'ACCEPTED';
  const myJobs = useMyJobs(accepted && isClient);
  const companyJobs = useCompanyJobs(request.companyId, accepted && !isClient && isManager);
  const assignedJobs = useAssignedJobs(accepted && !isClient && !isManager);
  const job = (isClient ? myJobs : isManager ? companyJobs : assignedJobs).data?.find(
    ({ jobRequestId }) => jobRequestId === request.id,
  );
  const offer = offers.data?.[0];
  const open = request.status === 'OPEN';
  const inspected = new Date(request.inspectionAt) <= new Date();

  return (
    <Screen onRefresh={() => Promise.all([refresh(), offers.refetch()])}>
      <View style={styles.header}>
        <Badge {...requestStatusLabel(request.status, request.inspectionAt)} />
        <Text variant="title">{request.title}</Text>
      </View>
      {open || accepted ? <ProgressRail done={accepted ? 2 : inspected ? 1 : 0} /> : null}
      <Columns
        main={
          <>
            <Card>
              {company.data ? <Fact icon="business">{company.data.companyName}</Fact> : null}
              {workerName ? <Fact icon="person">{workerName}</Fact> : null}
              <Fact icon="calendar">{`Оглед ${dateTime(request.inspectionAt)}`}</Fact>
              <Fact icon="location">{`${request.city}, ${request.address}`}</Fact>
              <Fact icon="flag">{`Готово до ${calendarDate(request.desiredDeadline)}`}</Fact>
              <Text>{request.description}</Text>
            </Card>
            {offers.isError ? <LoadError error={offers.error} onRetry={() => void offers.refetch()} /> : null}
            {offer ? <OfferCard offer={offer} canDecide={isClient && open} /> : null}
            {job ? (
              <Button
                label={isClient ? 'Към обекта' : 'Към обекта и ъпдейтите'}
                icon="arrow-forward"
                onPress={() => router.push({ pathname: '/job/[id]', params: { id: job.id } })}
              />
            ) : null}
            {open && !offer && offers.data ? (
              isManager ? (
                inspected ? (
                  <OfferForm requestId={request.id} suggestedDeadline={request.desiredDeadline} />
                ) : (
                  <Notice>След часа на огледа тук ще въведеш цената.</Notice>
                )
              ) : (
                <Notice>
                  {inspected
                    ? 'Огледът мина. Фирмата подготвя цената.'
                    : 'След огледа фирмата ще въведе цена. Ремонтът започва само ако я приемеш.'}
                </Notice>
              )
            ) : null}
          </>
        }
        aside={
          <>
            {isClient ? (
              company.data ? (
                <PhoneLink name={company.data.companyName} phone={company.data.phoneNumber} />
              ) : null
            ) : (
              <PhoneLink name={request.clientName} phone={request.clientPhone} />
            )}
            {open && isClient ? <CancelRequest id={request.id} /> : null}
            {open && !isClient && isManager ? <DeclineRequest id={request.id} /> : null}
          </>
        }
      />
    </Screen>
  );
}

function OfferCard({ offer, canDecide }: { offer: Offer; canDecide: boolean }) {
  const accept = useAction(
    () => jobService.acceptOffer(offer.id),
    (job) => router.replace({ pathname: '/job/[id]', params: { id: job.id } }),
  );
  const reject = useAction(() => jobService.rejectOffer(offer.id));

  return (
    <Section title={offer.status === 'REJECTED' ? 'Отказана цена' : 'Цена от фирмата'}>
      <Card>
        <Text variant="display">{price(offer.price)}</Text>
        <Text>{offer.description}</Text>
        <Fact icon="flag">{`Готово до ${calendarDate(offer.deadline)}`}</Fact>
        <Fact icon="camera">{`Ъпдейт от обекта ${updateInterval(offer.updateIntervalDays)}`}</Fact>
      </Card>
      {canDecide && offer.status === 'PENDING' ? (
        <>
          <ErrorNotice error={accept.error ?? reject.error} />
          <Button
            label={`Приеми ${price(offer.price)}`}

            icon="checkmark"
            onPress={() => accept.mutate()}
            loading={accept.isPending}
            disabled={reject.isPending}
          />
          <ConfirmButton
            label="Откажи цената"
            question="Заявката ще приключи и фирмата няма да може да предложи нова цена."
            confirmLabel="Откажи"
            onConfirm={() => reject.mutate()}
            loading={reject.isPending}
          />
        </>
      ) : null}
    </Section>
  );
}

const updateIntervals = [1, 2, 3, 5, 7];

function OfferForm({ requestId, suggestedDeadline }: { requestId: number; suggestedDeadline: string }) {
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [deadline, setDeadline] = useState(() => {
    const today = isoDate(new Date());
    return suggestedDeadline < today ? today : suggestedDeadline;
  });
  const [updateIntervalDays, setUpdateIntervalDays] = useState(2);
  const [amountError, setAmountError] = useState<string>();
  const send = useAction((value: number) =>
    jobService.createOffer(requestId, { price: value, description: description.trim(), deadline, updateIntervalDays }),
  );
  const submit = () => {
    const normalized = amount.trim().replace(',', '.');
    if (!/^\d{1,8}(\.\d{1,2})?$/.test(normalized) || Number(normalized) <= 0) {
      setAmountError('Въведи цена над 0, с до 2 знака след запетаята.');
      return;
    }
    setAmountError(undefined);
    send.mutate(Number(normalized));
  };

  return (
    <Section title="Въведи цена след огледа">
      <Field
        label="Цена в евро"
        value={amount}
        onChangeText={setAmount}
        keyboardType="decimal-pad"
        placeholder="120,50"
        error={amountError ?? fieldError(send.error, 'price')}
      />
      <Field
        label="Какво включва"
        value={description}
        onChangeText={setDescription}
        multiline
        maxLength={2000}
        error={fieldError(send.error, 'description')}
      />
      <Text variant="strong">Готово до</Text>
      <DayPicker value={deadline} onChange={setDeadline} days={60} />
      <View style={styles.interval}>
        <Text variant="strong">Колко често ще пускате ъпдейт</Text>
        <View style={styles.wrap}>
          {updateIntervals.map((days) => (
            <Chip
              key={days}
              label={updateInterval(days)}
              selected={days === updateIntervalDays}
              onPress={() => setUpdateIntervalDays(days)}
            />
          ))}
        </View>
        <Text variant="small">Клиентът приема този срок с цената. Закъсненията се виждат в профила на фирмата.</Text>
      </View>
      <ErrorNotice error={send.error} />
      <Button label="Изпрати цената" onPress={submit} loading={send.isPending} />
    </Section>
  );
}

function CancelRequest({ id }: { id: number }) {
  const cancel = useAction(() => jobService.cancelRequest(id));
  return (
    <>
      <ErrorNotice error={cancel.error} />
      <ConfirmButton
        label="Отмени заявката"
        question="Часът ще се освободи за други клиенти."
        confirmLabel="Отмени"
        onConfirm={() => cancel.mutate()}
        loading={cancel.isPending}
      />
    </>
  );
}

function DeclineRequest({ id }: { id: number }) {
  const decline = useAction(() => jobService.declineRequest(id));
  return (
    <>
      <ErrorNotice error={decline.error} />
      <ConfirmButton
        label="Откажи заявката"
        question="Клиентът ще види, че фирмата е отказала."
        confirmLabel="Откажи"
        onConfirm={() => decline.mutate()}
        loading={decline.isPending}
      />
    </>
  );
}

const styles = StyleSheet.create({
  header: { gap: 10 },
  interval: { gap: 10 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
});
