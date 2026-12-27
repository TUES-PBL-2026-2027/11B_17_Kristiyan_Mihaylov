import { router } from 'expo-router';
import { useState } from 'react';
import { ApiError } from '@/api/errors';
import { authService } from '@/api/auth-service';
import { AuthShell } from '@/components/auth-shell';
import { Button, ErrorNotice, Field, Notice } from '@/components/ui';
import { useAction } from '@/queries';
import { useSession } from '@/session';

export default function Login() {
  const { signIn } = useSession();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const login = useAction(() => signIn(email.trim(), password));
  const resend = useAction(() => authService.resendVerification(email.trim()));
  const unverified = login.error instanceof ApiError && /not verified/.test(login.error.detail);

  return (
    <AuthShell title="Влез в профила си" back={false}>
      <Field
        label="Имейл"
        icon="mail"
        value={email}
        onChangeText={setEmail}
        autoCapitalize="none"
        autoComplete="email"
        keyboardType="email-address"
      />
      <Field
        label="Парола"
        icon="lock-closed"
        value={password}
        onChangeText={setPassword}
        autoComplete="current-password"
        secureTextEntry
        onSubmitEditing={() => login.mutate()}
      />
      <ErrorNotice error={login.error} />
      {unverified ? (
        <Button label="Изпрати линка отново" kind="quiet" onPress={() => resend.mutate()} loading={resend.isPending} />
      ) : null}
      {resend.isSuccess ? <Notice tone="primary">Изпратихме нов линк. Провери и папката за спам.</Notice> : null}
      <ErrorNotice error={resend.error} />
      <Button
        label="Влез"
        onPress={() => login.mutate()}
        loading={login.isPending}
        disabled={!email.trim() || !password}
      />
      <Button label="Създай профил" kind="quiet" onPress={() => router.push('/register')} />
      <Button label="Забравена парола" kind="quiet" onPress={() => router.push('/forgot-password')} />
    </AuthShell>
  );
}
