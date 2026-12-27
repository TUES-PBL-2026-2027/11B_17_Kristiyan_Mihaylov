import { router, useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { fieldError } from '@/api/errors';
import { authService } from '@/api/auth-service';
import { AuthShell } from '@/components/auth-shell';
import { Button, ErrorNotice, Field, Notice } from '@/components/ui';
import { useAction } from '@/queries';
import { useSession } from '@/session';

export default function ResetPassword() {
  const { token } = useLocalSearchParams<{ token?: string }>();
  const { status } = useSession();
  const [newPassword, setNewPassword] = useState('');
  const reset = useAction(() => authService.resetPassword({ token: token ?? '', newPassword }));

  return (
    <AuthShell title="Избери нова парола">
      {!token ? <Notice tone="danger">Линкът не е пълен. Отвори го отново от имейла.</Notice> : null}
      {reset.isSuccess ? (
        <Notice tone="primary">Паролата е сменена. Влез с новата.</Notice>
      ) : (
        <Field
          label="Нова парола"
          icon="lock-closed"
          value={newPassword}
          onChangeText={setNewPassword}
          autoComplete="new-password"
          secureTextEntry
          hint="Поне 8 знака, на латиница."
          error={fieldError(reset.error, 'newPassword')}
        />
      )}
      <ErrorNotice error={reset.error} />
      {reset.isSuccess ? (
        <Button
          label={status === 'signedIn' ? 'Към началото' : 'Към вход'}
          onPress={() => router.replace(status === 'signedIn' ? '/' : '/login')}
        />
      ) : (
        <Button
          label="Смени паролата"
          onPress={() => reset.mutate()}
          loading={reset.isPending}
          disabled={!token || !newPassword}
        />
      )}
    </AuthShell>
  );
}
