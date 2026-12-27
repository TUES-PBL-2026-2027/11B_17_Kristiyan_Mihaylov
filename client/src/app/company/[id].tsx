import { Ionicons } from '@expo/vector-icons';
import { useLocalSearchParams } from 'expo-router';
import { StyleSheet, View } from 'react-native';
import type { Review } from '@/api/types';
import { BookingPanel } from '@/components/booking';
import { CompanyCover, OnTimeUpdates, Rating, StarRow } from '@/components/domain';
import {
  Avatar,
  Badge,
  Card,
  Columns,
  Empty,
  Fact,
  Loading,
  LoadError,
  PhoneLink,
  Screen,
  Section,
  Text,
} from '@/components/ui';
import { calendarDate, decimal, reviewCount } from '@/format';
import { serviceLabel } from '@/labels';
import { useCompany, useCompanyReviews, useCompanyWorkers } from '@/queries';
import { colors, fonts, radius, shadows } from '@/theme';

export default function CompanyScreen() {
  const companyId = Number(useLocalSearchParams<{ id: string }>().id);
  const company = useCompany(companyId);
  const reviews = useCompanyReviews(companyId);
  const workers = useCompanyWorkers(companyId);
  const refresh = () => Promise.all([company.refetch(), reviews.refetch(), workers.refetch()]);

  if (company.isError) {
    return (
      <Screen>
        <LoadError error={company.error} onRetry={() => void refresh()} />
      </Screen>
    );
  }
  if (!company.data) {
    return <Loading />;
  }
  const { data } = company;
  const approved = data.status === 'APPROVED';

  return (
    <Screen onRefresh={refresh}>
      <View style={styles.profile}>
        <CompanyCover serviceType={data.serviceType} height={130} />
        <View style={styles.profileBody}>
          <View style={styles.avatar}>
            <Avatar name={data.companyName} size={88} square />
          </View>
          <View style={styles.profileText}>
            <View style={styles.nameRow}>
              <Text variant="title">{data.companyName}</Text>
              {approved ? (
                <View style={styles.verified}>
                  <Ionicons name="shield-checkmark" size={15} color={colors.primary} />
                  <Text variant="small" style={styles.verifiedText}>
                    Одобрена
                  </Text>
                </View>
              ) : null}
            </View>
            <View style={styles.scores}>
              <Rating companyId={companyId} />
              <OnTimeUpdates companyId={companyId} />
            </View>
          </View>
        </View>
      </View>
      <Columns
        asideFirst
        main={
          <>
            <Section title="За фирмата">
              <Card>
                {data.description ? <Text>{data.description}</Text> : null}
                <Fact icon="build">{serviceLabel(data.serviceType)}</Fact>
                <Fact icon="location">{data.city}</Fact>
              </Card>
            </Section>
            <Section title="Майстори">
              {workers.data?.workers.length ? (
                <View style={styles.workers}>
                  {workers.data.workers.map(({ userId, displayName }) => (
                    <View key={userId} style={styles.worker}>
                      <Avatar name={displayName} size={40} />
                      <Text variant="strong">{displayName}</Text>
                    </View>
                  ))}
                </View>
              ) : (
                <Text>Фирмата още не е добавила майстори.</Text>
              )}
            </Section>
            <Section title="Оценки от завършени ремонти">
              {reviews.isError ? (
                <LoadError error={reviews.error} onRetry={() => void reviews.refetch()} />
              ) : !reviews.data ? (
                <Loading />
              ) : reviews.data.length === 0 ? (
                <Empty title="Още няма оценки" text="Първата ще дойде след първия завършен ремонт." />
              ) : (
                <>
                  <RatingSummary reviews={reviews.data} />
                  {reviews.data.map((review) => (
                    <Card key={review.id}>
                      <View style={styles.reviewHeader}>
                        <StarRow value={review.rating} size={18} />
                        <Text variant="small">{calendarDate(review.createdAt)}</Text>
                      </View>
                      {review.comment ? <Text>{review.comment}</Text> : null}
                      <Badge label="Завършен ремонт" tone="progress" />
                    </Card>
                  ))}
                </>
              )}
            </Section>
          </>
        }
        aside={
          <>
            {approved && workers.data?.workers.length ? <BookingPanel company={data} /> : null}
            <PhoneLink name={data.companyName} phone={data.phoneNumber} />
          </>
        }
      />
    </Screen>
  );
}

function RatingSummary({ reviews }: { reviews: Review[] }) {
  const average = reviews.reduce((sum, { rating }) => sum + rating, 0) / reviews.length;
  return (
    <Card>
      <View style={styles.summary}>
        <View style={styles.summaryScore}>
          <Text style={styles.score}>{decimal(average)}</Text>
          <StarRow value={average} />
          <Text variant="small">{reviewCount(reviews.length)}</Text>
        </View>
        <View style={styles.bars}>
          {[5, 4, 3, 2, 1].map((star) => {
            const count = reviews.filter(({ rating }) => rating === star).length;
            return (
              <View key={star} style={styles.barRow} accessible accessibilityLabel={`${star} звезди: ${count}`}>
                <Text variant="small">{star}</Text>
                <View style={styles.track}>
                  <View style={[styles.bar, { width: `${(count / reviews.length) * 100}%` }]} />
                </View>
                <Text variant="small" style={styles.barCount}>
                  {count}
                </Text>
              </View>
            );
          })}
        </View>
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  profile: {
    overflow: 'hidden',
    borderRadius: radius.large + 4,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
    boxShadow: shadows.card,
  },
  profileBody: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-end', gap: 16, padding: 20, paddingTop: 0 },
  avatar: { marginTop: -40, padding: 5, borderRadius: 30, backgroundColor: colors.surface },
  profileText: { flexGrow: 1, flexShrink: 1, flexBasis: 230, gap: 6, paddingTop: 12 },
  scores: { flexDirection: 'row', flexWrap: 'wrap', columnGap: 18, rowGap: 6 },
  nameRow: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 10 },
  verified: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: radius.pill,
    backgroundColor: colors.primarySoft,
  },
  verifiedText: { color: colors.primaryPressed, fontFamily: fonts.bold },
  workers: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  worker: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    padding: 8,
    paddingRight: 18,
    borderRadius: radius.pill,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
  },
  reviewHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  summary: { flexDirection: 'row', alignItems: 'center', gap: 24 },
  summaryScore: { alignItems: 'center', gap: 4 },
  score: { fontFamily: fonts.heavy, fontSize: 44, lineHeight: 52, letterSpacing: -1.5, color: colors.deep },
  bars: { flex: 1, gap: 5 },
  barRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  track: { flex: 1, height: 8, borderRadius: radius.pill, backgroundColor: colors.sunken, overflow: 'hidden' },
  bar: { height: 8, borderRadius: radius.pill, backgroundColor: colors.bright },
  barCount: { width: 20, textAlign: 'right' },
});
