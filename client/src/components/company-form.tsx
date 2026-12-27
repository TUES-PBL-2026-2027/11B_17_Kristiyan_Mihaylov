import { fieldError } from '@/api/errors';
import type { CompanyUpdate } from '@/api/company-service';
import { ServicePicker } from './domain';
import { Field, Section } from './ui';

export function CompanyFields({
  value,
  onChange,
  error,
}: {
  value: CompanyUpdate;
  onChange: (value: CompanyUpdate) => void;
  error: unknown;
}) {
  return (
    <>
      <Section title="Услуга">
        <ServicePicker value={value.serviceType} onChange={(serviceType) => onChange({ ...value, serviceType })} />
      </Section>
      <Field
        label="Град"
        value={value.city}
        onChangeText={(city) => onChange({ ...value, city })}
        error={fieldError(error, 'city')}
      />
      <Field
        label="Телефон на фирмата"
        value={value.phoneNumber}
        onChangeText={(phoneNumber) => onChange({ ...value, phoneNumber })}
        keyboardType="phone-pad"
        placeholder="0888123456"
        error={fieldError(error, 'phoneNumber')}
      />
      <Field
        label="Описание"
        value={value.description}
        onChangeText={(description) => onChange({ ...value, description })}
        multiline
        maxLength={1000}
        hint="По желание. Клиентите го виждат в профила на фирмата."
      />
    </>
  );
}

export const cleaned = <T extends CompanyUpdate>(form: T): T => ({
  ...form,
  city: form.city.trim(),
  phoneNumber: form.phoneNumber.replace(/\s/g, ''),
  description: form.description.trim(),
});
