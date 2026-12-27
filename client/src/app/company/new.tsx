import { router } from 'expo-router';
import { useState } from 'react';
import { fieldError } from '@/api/errors';
import { companyService, type NewCompany } from '@/api/company-service';
import { cleaned, CompanyFields } from '@/components/company-form';
import { Button, Card, ErrorNotice, Field, Screen, Text } from '@/components/ui';
import { useAction } from '@/queries';

export default function NewCompanyScreen() {
  const [form, setForm] = useState<NewCompany>({
    companyName: '',
    EIK: '',
    serviceType: 'PLUMBING',
    description: '',
    phoneNumber: '',
    city: '',
  });
  const create = useAction(
    () => companyService.create({ ...cleaned(form), companyName: form.companyName.trim(), EIK: form.EIK.trim() }),
    () => router.back(),
  );

  return (
    <Screen width="narrow">
      <Text>Администратор преглежда всяка фирма, преди клиентите да я видят.</Text>
      <Card>
        <Field
          label="Име на фирмата"
          value={form.companyName}
          onChangeText={(companyName) => setForm({ ...form, companyName })}
          maxLength={150}
          error={fieldError(create.error, 'companyName')}
        />
        <Field
          label="ЕИК"
          value={form.EIK}
          onChangeText={(EIK) => setForm({ ...form, EIK })}
          keyboardType="number-pad"
          maxLength={13}
          hint="9 или 13 цифри. После не може да се сменя."
          error={fieldError(create.error, 'EIK')}
        />
        <CompanyFields value={form} onChange={(value) => setForm({ ...form, ...value })} error={create.error} />
      </Card>
      <ErrorNotice error={create.error} />
      <Button label="Изпрати за одобрение" onPress={() => create.mutate()} loading={create.isPending} />
    </Screen>
  );
}
