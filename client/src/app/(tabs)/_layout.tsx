import { Tabs } from 'expo-router/js-tabs';
import { BottomBar, TopBar, useMemberRoles } from '@/components/navigation';
import { Loading } from '@/components/ui';
import { colors, useIsWide } from '@/theme';

export default function TabsLayout() {
  const wide = useIsWide();
  const { isWorker, isManager, isPending } = useMemberRoles();

  if (isPending) {
    return <Loading />;
  }

  return (
    <Tabs
      tabBar={() => (wide ? <TopBar /> : <BottomBar />)}
      screenOptions={{
        headerShown: false,
        tabBarPosition: wide ? 'top' : 'bottom',
        sceneStyle: { backgroundColor: colors.background },
      }}
    >
      <Tabs.Screen name="index" options={{ title: 'Trustage' }} />
      <Tabs.Screen name="companies" options={{ title: 'Фирми' }} />
      <Tabs.Screen name="orders" options={{ title: 'Поръчки' }} />
      <Tabs.Protected guard={isWorker}>
        <Tabs.Screen name="work" options={{ title: 'Работа' }} />
      </Tabs.Protected>
      <Tabs.Protected guard={isManager}>
        <Tabs.Screen name="company" options={{ title: 'Моята фирма' }} />
      </Tabs.Protected>
      <Tabs.Screen name="profile" options={{ title: 'Профил' }} />
    </Tabs>
  );
}
