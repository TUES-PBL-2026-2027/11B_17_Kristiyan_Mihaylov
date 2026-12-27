import { router } from 'expo-router';
import { useState } from 'react';
import { fieldError } from '@/api/errors';
import { authService, type Registration } from '@/api/auth-service';
import { AuthShell } from '@/components/auth-shell';
import { Button, ErrorNotice, Field, Notice } from '@/components/ui';
import { useAction } from '@/queries';

const empty: Registration = { firstName: '', lastName: '', phoneNumber: '', email: '', password: '' };

export default function Register() {
  const [form, setForm] = useState(empty);
  const change = (field: keyof Registration) => (value: string) => setForm({ ...form, [field]: value });
  const register = useAction(() =>
    authService.register({ ...form, email: form.email.trim(), phoneNumber: form.phoneNumber.replace(/\s/g, '') }),
  );

  if (register.isSuccess) {
    return (
      <AuthShell title="Провери пощата си">
        <Notice tone="primary">
          {`Изпратихме линк за потвърждение на ${form.email.trim()}. Отвори го и после влез в профила си.`}
        </Notice>
        <Button label="Към вход" onPress={() => router.replace('/login')} />
      </AuthShell>
    );
  }

  return (
    <AuthShell title="Създай профил" subtitle="Един профил за всичко: клиент, майстор или собственик на фирма.">
      <Field
        label="Име"
        icon="person"
        value={form.firstName}
        onChangeText={change('firstName')}
        autoComplete="given-name"
        error={fieldError(register.error, 'firstName')}
      />
      <Field
        label="Фамилия"
        icon="person"
        value={form.lastName}
        onChangeText={change('lastName')}
        autoComplete="family-name"
        error={fieldError(register.error, 'lastName')}
      />
      <Field
        label="Телефон"
        icon="call"
        value={form.phoneNumber}
        onChangeText={change('phoneNumber')}
        autoComplete="tel"
        keyboardType="phone-pad"
        placeholder="0888123456"
        hint="Вижда се само от фирмата, при която запазиш оглед."
        error={fieldError(register.error, 'phoneNumber')}
      />
      <Field
        label="Имейл"
        icon="mail"
        value={form.email}
        onChangeText={change('email')}
        autoCapitalize="none"
        autoComplete="email"
        keyboardType="email-address"
        error={fieldError(register.error, 'email')}
      />
      <Field
        label="Парола"
        icon="lock-closed"
        value={form.password}
        onChangeText={change('password')}
        autoComplete="new-password"
        secureTextEntry
        hint="Поне 8 знака, на латиница."
        error={fieldError(register.error, 'password')}
      />
      <ErrorNotice error={register.error} />
      <Button label="Създай профил" onPress={() => register.mutate()} loading={register.isPending} />
    </AuthShell>
  );
}
