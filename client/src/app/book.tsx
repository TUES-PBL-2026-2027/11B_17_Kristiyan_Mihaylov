import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { fieldError } from '@/api/errors';
import { jobService } from '@/api/job-service';
import { DayPicker } from '@/components/pickers';
import { Button, Card, ErrorNotice, Fact, Field, Screen, Section, Text } from '@/components/ui';
import { dateTime, daysFromToday, isoDate } from '@/format';
import { useAction } from '@/queries';

export default function Book() {
  const params = useLocalSearchParams<{
    companyId: string;
    companyName: string;
    workerId: string;
    workerName: string;
    inspectionAt: string;
    city: string;
  }>();
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [city, setCity] = useState(params.city ?? '');
  const [address, setAddress] = useState('');
  const [desiredDeadline, setDesiredDeadline] = useState(() => isoDate(daysFromToday(14)));
  const book = useAction(
    () =>
      jobService.createRequest({
        companyId: Number(params.companyId),
        workerId: Number(params.workerId),
        inspectionAt: params.inspectionAt,
        title: title.trim(),
        description: description.trim(),
        city: city.trim(),
        address: address.trim(),
        desiredDeadline,
      }),
    (request) => {
      router.dismissAll();
      router.push({ pathname: '/request/[id]', params: { id: request.id } });
    },
  );

  return (
    <Screen width="narrow">
      <Card>
        <Text variant="heading">{params.companyName}</Text>
        <Fact icon="person">{params.workerName ?? ''}</Fact>
        <Fact icon="calendar">{dateTime(params.inspectionAt)}</Fact>
      </Card>
      <Card>
        <Field
          label="Какъв е проблемът"
          value={title}
          onChangeText={setTitle}
          placeholder="Тече мивката в кухнята"
          maxLength={150}
          error={fieldError(book.error, 'title')}
        />
        <Field
          label="Опиши го"
          value={description}
          onChangeText={setDescription}
          placeholder="Откога е, къде точно, какво вече си пробвал"
          multiline
          maxLength={2000}
          error={fieldError(book.error, 'description')}
        />
        <Field label="Град" value={city} onChangeText={setCity} error={fieldError(book.error, 'city')} />
        <Field
          label="Адрес"
          value={address}
          onChangeText={setAddress}
          autoComplete="street-address"
          hint="Виждат го само фирмата и майсторите ѝ."
          error={fieldError(book.error, 'address')}
        />
        <Section title="До кога искаш да е готово">
          <DayPicker value={desiredDeadline} onChange={setDesiredDeadline} days={60} />
        </Section>
      </Card>
      <ErrorNotice error={book.error} />
      <Button label="Запази оглед" onPress={() => book.mutate()} loading={book.isPending} />
    </Screen>
  );
}
