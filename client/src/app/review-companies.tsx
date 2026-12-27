import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { companyService } from '@/api/company-service';
import type { Company } from '@/api/types';
import { Button, Card, Empty, ErrorNotice, Fact, Field, Loading, LoadError, Screen, Text } from '@/components/ui';
import { serviceLabel } from '@/labels';
import { useAction } from '@/queries';

export default function ReviewCompanies() {
  const { data, error, refetch } = useQuery({ queryKey: ['pending-companies'], queryFn: companyService.pending });

  return (
    <Screen width="narrow" onRefresh={refetch}>
      {error ? (
        <LoadError error={error} onRetry={() => void refetch()} />
      ) : !data ? (
        <Loading />
      ) : data.length === 0 ? (
        <Empty title="Всичко е прегледано" text="Няма фирми, които чакат одобрение." />
      ) : (
        data.map((company) => <PendingCompany key={company.id} company={company} />)
      )}
    </Screen>
  );
}

function PendingCompany({ company }: { company: Company }) {
  const [rejecting, setRejecting] = useState(false);
  const [reason, setReason] = useState('');
  const approve = useAction(() => companyService.approve(company.id));
  const reject = useAction(() => companyService.reject(company.id, reason.trim()));

  return (
    <Card>
      <Text variant="heading">{company.companyName}</Text>
      <Fact icon="document-text">{`ЕИК ${company.EIK}`}</Fact>
      <Fact icon="build">{serviceLabel(company.serviceType)}</Fact>
      <Fact icon="location">{company.city}</Fact>
      <Fact icon="call">{company.phoneNumber}</Fact>
      {company.description ? <Text>{company.description}</Text> : null}
      <ErrorNotice error={approve.error ?? reject.error} />
      {rejecting ? (
        <>
          <Field
            label="Причина за отказа"
            value={reason}
            onChangeText={setReason}
            multiline
            maxLength={500}
            hint="Собственикът ще я види."
          />
          <Button
            label="Откажи фирмата"
            kind="danger"
            onPress={() => reject.mutate()}
            loading={reject.isPending}
            disabled={!reason.trim()}
          />
          <Button label="Назад" kind="quiet" onPress={() => setRejecting(false)} />
        </>
      ) : (
        <>
          <Button label="Одобри" icon="checkmark" onPress={() => approve.mutate()} loading={approve.isPending} />
          <Button label="Откажи" kind="quiet" onPress={() => setRejecting(true)} />
        </>
      )}
    </Card>
  );
}
