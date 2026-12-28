import { StyleSheet, View } from 'react-native';
import { companyService } from '@/api/company-service';
import { roleLabels } from '@/labels';
import { useAction, useMyInvitations } from '@/queries';
import { Avatar, Button, Card, ConfirmButton, ErrorNotice, Section, Text } from './ui';

export function MyInvitations() {
  const { data } = useMyInvitations();
  const accept = useAction((id: number) => companyService.acceptInvitation(id));
  const decline = useAction((id: number) => companyService.declineInvitation(id));
  const error = accept.error ?? decline.error;

  if (!data?.length && !error) {
    return null;
  }
  return (
    <Section title="Покани за работа">
      <ErrorNotice error={error} />
      {data?.map(({ id, companyName, role }) => (
        <Card key={id}>
          <View style={styles.row}>
            <Avatar name={companyName} size={52} square />
            <View style={styles.fill}>
              <Text variant="heading">{companyName}</Text>
              <Text>Кани те в екипа си като {roleLabels[role].toLowerCase()}.</Text>
            </View>
          </View>
          <Button
            label="Приеми"
            icon="checkmark"
            onPress={() => accept.mutate(id)}
            loading={accept.isPending && accept.variables === id}
            disabled={decline.isPending}
          />
          <ConfirmButton
            label="Откажи"
            question={`Да откажем ли поканата от ${companyName}?`}
            confirmLabel="Откажи поканата"
            onConfirm={() => decline.mutate(id)}
            loading={decline.isPending && decline.variables === id}
          />
        </Card>
      ))}
    </Section>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 14 },
});
