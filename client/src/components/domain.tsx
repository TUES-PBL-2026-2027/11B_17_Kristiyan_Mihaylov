import { Ionicons } from '@expo/vector-icons';
import { LinearGradient } from 'expo-linear-gradient';
import { router } from 'expo-router';
import { Pressable, StyleSheet, View } from 'react-native';
import type { Company, Job, JobRequest, ServiceType } from '@/api/types';
import { calendarDate, dateTime, decimal, price, reviewCount } from '@/format';
import { jobStatusLabels, requestStatusLabel, serviceInfo, services, type IconName } from '@/labels';
import { isUpdateOverdue, useCompanyRating, useUpdateStats, type Order } from '@/queries';
import { colors, fonts, gradients, radius, shadows } from '@/theme';
import { Avatar, Badge, Card, Chip, Fact, IconTile, Text } from './ui';

const steps: { label: string; icon: IconName }[] = [
  { label: 'Оглед', icon: 'calendar' },
  { label: 'Цена', icon: 'pricetag' },
  { label: 'Ремонт', icon: 'hammer' },
  { label: 'Оценка', icon: 'star' },
];

export function ProgressRail({ done, compact = false }: { done: number; compact?: boolean }) {
  return (
    <View
      style={compact ? styles.railCompact : styles.rail}
      accessible
      accessibilityLabel={done >= steps.length ? 'Всички стъпки са завършени' : `Текуща стъпка: ${steps[done].label}`}
    >
      {steps.map(({ label, icon }, index) => {
        const complete = index < done;
        const current = index === done;
        return (
          <View key={label} style={styles.step}>
            {index > 0 ? (
              <View style={styles.connector}>
                <View style={[styles.connectorLine, index <= done && { backgroundColor: colors.primary }]} />
              </View>
            ) : null}
            <View style={[styles.node, complete && styles.nodeDone, current && styles.nodeCurrent]}>
              <Ionicons
                name={complete ? 'checkmark' : icon}
                size={17}
                color={complete ? colors.surface : current ? colors.primary : '#7C8FB5'}
              />
            </View>
            <Text
              variant="small"
              style={{
                color: complete || current ? colors.ink : colors.muted,
                fontFamily: current ? fonts.heavy : fonts.semibold,
              }}
            >
              {label}
            </Text>
          </View>
        );
      })}
    </View>
  );
}

export function StarRow({ value, size = 16 }: { value: number; size?: number }) {
  return (
    <View style={styles.stars} accessible accessibilityLabel={`${decimal(value)} от 5 звезди`}>
      {[1, 2, 3, 4, 5].map((star) => (
        <Ionicons
          key={star}
          name={value >= star - 0.25 ? 'star' : value >= star - 0.75 ? 'star-half' : 'star-outline'}
          size={size}
          color={value >= star - 0.75 ? colors.bright : colors.sky}
        />
      ))}
    </View>
  );
}

export function Rating({ companyId, onDark = false }: { companyId: number; onDark?: boolean }) {
  const { data } = useCompanyRating(companyId);
  if (!data) {
    return <View style={styles.ratingPlaceholder} />;
  }
  if (data.averageRating === null) {
    return (
      <View style={styles.rating}>
        <Ionicons name="star-outline" size={16} color={onDark ? colors.onDark : colors.muted} />
        <Text variant="small" style={onDark && { color: colors.onDark }}>
          Още няма оценки
        </Text>
      </View>
    );
  }
  return (
    <View style={styles.rating}>
      <Ionicons name="star" size={16} color={onDark ? colors.surface : colors.bright} />
      <Text variant="strong" style={onDark && { color: colors.surface }}>
        {decimal(data.averageRating)}
      </Text>
      <Text variant="small" style={onDark && { color: colors.onDark }}>
        {reviewCount(data.reviewCount)}
      </Text>
    </View>
  );
}

export function OnTimeUpdates({ companyId, onDark = false }: { companyId: number; onDark?: boolean }) {
  const { data } = useUpdateStats(companyId);
  if (!data) {
    return null;
  }
  if (data.onTimePercent === null) {
    return (
      <View style={styles.rating}>
        <Ionicons name="time-outline" size={16} color={onDark ? colors.onDark : colors.muted} />
        <Text variant="small" style={onDark && { color: colors.onDark }}>
          Още няма ъпдейти по време на ремонт
        </Text>
      </View>
    );
  }
  return (
    <View style={styles.rating}>
      <Ionicons name="time" size={16} color={onDark ? colors.surface : colors.bright} />
      <Text variant="strong" style={onDark && { color: colors.surface }}>
        {`${data.onTimePercent}%`}
      </Text>
      <Text variant="small" style={onDark && { color: colors.onDark }}>
        ъпдейти навреме
      </Text>
    </View>
  );
}

export function CompanyCover({ serviceType, height = 84 }: { serviceType: ServiceType; height?: number }) {
  const { icon } = serviceInfo(serviceType);
  return (
    <LinearGradient
      colors={gradients.hero}
      start={{ x: 0, y: 0 }}
      end={{ x: 1, y: 1 }}
      style={[styles.cover, { height }]}
    >
      <Ionicons name={icon} size={height * 1.35} color="rgba(255, 255, 255, 0.12)" style={styles.coverIcon} />
      <Ionicons name={icon} size={height * 0.5} color="rgba(255, 255, 255, 0.1)" style={styles.coverIconSmall} />
    </LinearGradient>
  );
}

export function CompanyCard({ company }: { company: Company }) {
  const service = serviceInfo(company.serviceType);
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={company.companyName}
      onPress={() => router.push({ pathname: '/company/[id]', params: { id: company.id } })}
      style={({ pressed, hovered }: { pressed: boolean; hovered?: boolean }) => [
        styles.companyCard,
        (pressed || hovered) && { borderColor: colors.sky, boxShadow: shadows.raised },
      ]}
    >
      <CompanyCover serviceType={company.serviceType} />
      <View style={styles.companyBody}>
        <View style={styles.companyTop}>
          <View style={styles.companyAvatar}>
            <Avatar name={company.companyName} size={56} square />
          </View>
          <Rating companyId={company.id} />
        </View>
        <Text variant="heading" numberOfLines={1}>
          {company.companyName}
        </Text>
        <Text numberOfLines={2} style={styles.companyDescription}>
          {company.description || service.hint}
        </Text>
        <View style={styles.companyMeta}>
          <View style={styles.meta}>
            <Ionicons name={service.icon} size={15} color={colors.primary} />
            <Text variant="small">{service.label}</Text>
          </View>
          <View style={[styles.meta, styles.shrink]}>
            <Ionicons name="location" size={15} color={colors.primary} />
            <Text variant="small" numberOfLines={1}>
              {company.city}
            </Text>
          </View>
        </View>
      </View>
    </Pressable>
  );
}

const openRequest = (id: number) => router.push({ pathname: '/request/[id]', params: { id } });
const openJob = (id: number) => router.push({ pathname: '/job/[id]', params: { id } });

export function OrderCard({ order: { request, job, done } }: { order: Order }) {
  const status = job ? jobStatusLabels[job.status] : requestStatusLabel(request.status, request.inspectionAt);
  const stopped = job?.status === 'CANCELLED' || request.status === 'CANCELLED' || request.status === 'DECLINED';
  return (
    <Card onPress={() => (job ? openJob(job.id) : openRequest(request.id))}>
      <View style={styles.orderHeader}>
        <IconTile icon={serviceInfo(request.serviceType).icon} />
        <View style={styles.flex}>
          <Text variant="heading">{request.title}</Text>
          <Text variant="small">
            {job ? `Срок ${calendarDate(job.deadline)}` : `Оглед ${dateTime(request.inspectionAt)}`}
          </Text>
        </View>
        {job ? <Text variant="heading">{price(job.price)}</Text> : null}
      </View>
      {stopped ? null : <ProgressRail done={done} compact />}
      <Badge {...status} />
    </Card>
  );
}

export function RequestCard({ request }: { request: JobRequest }) {
  return (
    <Card onPress={() => openRequest(request.id)}>
      <View style={styles.orderHeader}>
        <IconTile icon={serviceInfo(request.serviceType).icon} />
        <View style={styles.flex}>
          <Text variant="heading">{request.title}</Text>
          <Text variant="small">{request.clientName}</Text>
        </View>
      </View>
      <Fact icon="calendar">{dateTime(request.inspectionAt)}</Fact>
      <Fact icon="location">{`${request.city}, ${request.address}`}</Fact>
      <Badge {...requestStatusLabel(request.status, request.inspectionAt)} />
    </Card>
  );
}

export function JobCard({ job }: { job: Job }) {
  return (
    <Card onPress={() => openJob(job.id)}>
      <View style={styles.orderHeader}>
        <IconTile icon="hammer" />
        <View style={styles.flex}>
          <Text variant="heading">{job.title}</Text>
          <Text variant="small">{job.clientName}</Text>
        </View>
        <Text variant="heading">{price(job.price)}</Text>
      </View>
      <Fact icon="flag">{`Срок ${calendarDate(job.deadline)}`}</Fact>
      <Fact icon="location">{`${job.city}, ${job.address}`}</Fact>
      {job.status === 'IN_PROGRESS' && job.nextUpdateDue ? (
        <Fact icon="camera">{`Ъпдейт до ${dateTime(job.nextUpdateDue)}`}</Fact>
      ) : null}
      <View style={styles.wrap}>
        <Badge {...jobStatusLabels[job.status]} />
        {isUpdateOverdue(job) ? <Badge label="Закъснява ъпдейт" tone="danger" /> : null}
      </View>
    </Card>
  );
}

export function ServicePicker({ value, onChange }: { value: ServiceType; onChange: (value: ServiceType) => void }) {
  return (
    <View style={styles.wrap}>
      {services.map((service) => (
        <Chip
          key={service.type}
          label={service.label}
          icon={service.icon}
          selected={service.type === value}
          onPress={() => onChange(service.type)}
        />
      ))}
    </View>
  );
}

export function ServiceTile({ type }: { type: ServiceType }) {
  const { label, hint, icon } = serviceInfo(type);
  return (
    <Pressable
      accessibilityRole="link"
      accessibilityLabel={label}
      onPress={() => router.navigate({ pathname: '/companies', params: { service: type } })}
      style={({ pressed, hovered }: { pressed: boolean; hovered?: boolean }) => [
        styles.serviceTile,
        (pressed || hovered) && { borderColor: colors.sky, boxShadow: shadows.raised },
      ]}
    >
      <IconTile icon={icon} />
      <View style={styles.serviceText}>
        <Text variant="heading" numberOfLines={1}>
          {label}
        </Text>
        <Text variant="small" numberOfLines={2}>
          {hint}
        </Text>
      </View>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  shrink: { flexShrink: 1 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  rail: {
    flexDirection: 'row',
    paddingVertical: 20,
    paddingHorizontal: 8,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  railCompact: { flexDirection: 'row', paddingTop: 14, borderTopWidth: 1, borderTopColor: colors.line },
  step: { flex: 1, alignItems: 'center', gap: 7 },
  connector: { position: 'absolute', top: 17, right: '50%', width: '100%', paddingHorizontal: 24 },
  connectorLine: { height: 3, borderRadius: 2, backgroundColor: colors.line },
  node: {
    width: 36,
    height: 36,
    borderRadius: 18,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.line,
    backgroundColor: colors.sunken,
  },
  nodeDone: { backgroundColor: colors.primary, borderColor: colors.primary },
  nodeCurrent: {
    backgroundColor: colors.surface,
    borderColor: colors.primary,
    boxShadow: '0px 0px 0px 4px rgba(46, 123, 255, 0.18)',
  },
  stars: { flexDirection: 'row', gap: 2 },
  rating: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  ratingPlaceholder: { height: 21 },
  cover: { overflow: 'hidden' },
  coverIcon: { position: 'absolute', right: -10, top: -14, transform: [{ rotate: '-12deg' }] },
  coverIconSmall: { position: 'absolute', right: '46%', top: '34%', transform: [{ rotate: '14deg' }] },
  companyCard: {
    overflow: 'hidden',
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  companyBody: { paddingHorizontal: 18, paddingBottom: 18, gap: 5 },
  companyTop: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  companyAvatar: { marginTop: -30, padding: 4, marginLeft: -4, borderRadius: 20, backgroundColor: colors.surface },
  companyDescription: { color: colors.muted, minHeight: 46 },
  companyMeta: {
    flexDirection: 'row',
    gap: 16,
    marginTop: 8,
    paddingTop: 12,
    borderTopWidth: 1,
    borderTopColor: colors.line,
  },
  meta: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  orderHeader: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  serviceTile: {
    flex: 1,
    padding: 16,
    gap: 12,
    borderRadius: radius.large,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  serviceText: { gap: 2, minHeight: 60 },
});
