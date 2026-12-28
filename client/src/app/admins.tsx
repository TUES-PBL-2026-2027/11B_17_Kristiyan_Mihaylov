import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { authService } from '@/api/auth-service';
import { fieldError } from '@/api/errors';
import {
  Avatar,
  Button,
  Card,
  ConfirmButton,
  ErrorNotice,
  Field,
  Loading,
  LoadError,
  Notice,
  Screen,
  Section,
  Text,
} from '@/components/ui';
import { useAction } from '@/queries';

export default function Admins() {
  const { data, error, refetch } = useQuery({ queryKey: ['admins'], queryFn: authService.admins });
  const [email, setEmail] = useState('');
  const add = useAction(
    () => authService.addAdmin(email.trim()),
    () => setEmail(''),
  );
  const remove = useAction((userId: number) => authService.removeAdmin(userId));

  if (error) {
    return (
      <Screen width="narrow">
        <LoadError error={error} onRetry={() => void refetch()} />
      </Screen>
    );
  }
  if (!data) {
    return <Loading />;
  }
  return (
    <Screen width="narrow" onRefresh={refetch}>
      <Section title="Добави администратор">
        <Card>
          <Field
            label="Имейл"
            icon="mail"
            value={email}
            onChangeText={setEmail}
            autoCapitalize="none"
            keyboardType="email-address"
            hint="Човекът трябва да има потвърден профил. Ще може да одобрява и отказва фирми."
            error={fieldError(add.error, 'email')}
          />
          <ErrorNotice error={add.error} />
          {add.isSuccess ? <Notice tone="primary">Администраторът е добавен.</Notice> : null}
          <Button
            label="Добави"
            icon="person-add"
            onPress={() => add.mutate()}
            loading={add.isPending}
            disabled={!email.trim()}
          />
        </Card>
      </Section>
      <Section title="Администратори">
        <ErrorNotice error={remove.error} />
        {data.map((admin) => {
          const name = `${admin.firstName} ${admin.lastName}`;
          return (
            <Card key={admin.id}>
              <View style={styles.row}>
                <Avatar name={name} size={46} />
                <View style={styles.fill}>
                  <Text variant="heading">{name}</Text>
                  <Text variant="small">{admin.email}</Text>
                </View>
              </View>
              {admin.systemAdmin ? (
                <Text variant="small">Системен администратор</Text>
              ) : (
                <ConfirmButton
                  label="Премахни"
                  question={`Да спре ли ${name} да бъде администратор?`}
                  confirmLabel="Премахни администратора"
                  onConfirm={() => remove.mutate(admin.id)}
                  loading={remove.isPending && remove.variables === admin.id}
                />
              )}
            </Card>
          );
        })}
      </Section>
    </Screen>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12 },
});
