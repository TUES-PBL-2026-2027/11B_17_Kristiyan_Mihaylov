import { useState } from 'react';
import { authService } from '@/api/auth-service';
import { AuthShell } from '@/components/auth-shell';
import { Button, ErrorNotice, Field, Notice } from '@/components/ui';
import { useAction } from '@/queries';

export default function ForgotPassword() {
  const [email, setEmail] = useState('');
  const send = useAction(() => authService.forgotPassword(email.trim()));

  return (
    <AuthShell title="Ще ти пратим линк за нова парола">
      <Field
        label="Имейл"
        icon="mail"
        value={email}
        onChangeText={setEmail}
        autoCapitalize="none"
        autoComplete="email"
        keyboardType="email-address"
      />
      {send.isSuccess ? (
        <Notice tone="primary">Ако има профил с този имейл, линкът е изпратен. Важи 30 минути.</Notice>
      ) : null}
      <ErrorNotice error={send.error} />
      <Button label="Изпрати линк" onPress={() => send.mutate()} loading={send.isPending} disabled={!email.trim()} />
    </AuthShell>
  );
}
