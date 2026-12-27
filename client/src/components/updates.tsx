import { Ionicons } from '@expo/vector-icons';
import { useState } from 'react';
import { ActivityIndicator, Image, Modal, Pressable, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { fieldError } from '@/api/errors';
import { jobService } from '@/api/job-service';
import type { Job, JobUpdate } from '@/api/types';
import { dateTime, updateInterval } from '@/format';
import { MAX_PHOTOS, pickPhotos } from '@/photos';
import { isUpdateOverdue, useAction, useCompany, useCompanyWorkers, useJobUpdates, usePhoto } from '@/queries';
import { colors, radius } from '@/theme';
import { Avatar, Badge, Button, Card, ErrorNotice, Field, Loading, LoadError, Notice, Section, Text } from './ui';

export function Updates({ job, canPost }: { job: Job; canPost: boolean }) {
  const updates = useJobUpdates(job.id);
  const workers = useCompanyWorkers(job.companyId);
  const company = useCompany(job.companyId);
  const [openPhoto, setOpenPhoto] = useState<number | null>(null);
  const authorOf = ({ authorId }: JobUpdate) =>
    workers.data?.workers.find(({ userId }) => userId === authorId)?.displayName ??
    company.data?.companyName ??
    'Фирмата';

  return (
    <Section title="Ъпдейти от обекта">
      <Deadline job={job} />
      {canPost ? <UpdateForm jobId={job.id} /> : null}
      {updates.isError ? (
        <LoadError error={updates.error} onRetry={() => void updates.refetch()} />
      ) : !updates.data ? (
        <Loading />
      ) : updates.data.length === 0 ? (
        <Text style={styles.muted}>Още няма ъпдейти.</Text>
      ) : (
        updates.data.map((update) => (
          <Card key={update.id}>
            <View style={styles.header}>
              <Avatar name={authorOf(update)} size={40} />
              <View style={styles.fill}>
                <Text variant="strong">{authorOf(update)}</Text>
                <Text variant="small">{dateTime(update.createdAt)}</Text>
              </View>
              {update.late ? <Badge label="Закъснял" tone="danger" /> : null}
            </View>
            <Text>{update.comment}</Text>
            {update.photos.length > 0 ? (
              <View style={styles.photos}>
                {update.photos.map(({ id }, index) => (
                  <Pressable
                    key={id}
                    accessibilityRole="button"
                    accessibilityLabel={`Отвори снимка ${index + 1}`}
                    onPress={() => setOpenPhoto(id)}
                    style={styles.photo}
                  >
                    <Photo jobId={job.id} photoId={id} />
                  </Pressable>
                ))}
              </View>
            ) : null}
          </Card>
        ))
      )}
      {openPhoto !== null ? (
        <PhotoViewer jobId={job.id} photoId={openPhoto} onClose={() => setOpenPhoto(null)} />
      ) : null}
    </Section>
  );
}

function Deadline({ job }: { job: Job }) {
  if (job.status === 'SCHEDULED') {
    return (
      <Notice>{`След началото на ремонта фирмата пуска ъпдейт ${updateInterval(job.updateIntervalDays)}.`}</Notice>
    );
  }
  if (job.status !== 'IN_PROGRESS' || !job.nextUpdateDue) {
    return null;
  }
  return isUpdateOverdue(job) ? (
    <Notice tone="danger">{`Ъпдейтът закъснява. Срокът беше ${dateTime(job.nextUpdateDue)}.`}</Notice>
  ) : (
    <Notice tone="progress">{`Следващ ъпдейт до ${dateTime(job.nextUpdateDue)}.`}</Notice>
  );
}

function UpdateForm({ jobId }: { jobId: number }) {
  const [comment, setComment] = useState('');
  const [photos, setPhotos] = useState<string[]>([]);
  const [picking, setPicking] = useState(false);
  const [photoError, setPhotoError] = useState(false);
  const send = useAction(
    () => jobService.createUpdate(jobId, comment.trim(), photos),
    () => {
      setComment('');
      setPhotos([]);
    },
  );
  const addPhotos = async () => {
    setPicking(true);
    setPhotoError(false);
    try {
      const picked = await pickPhotos(MAX_PHOTOS - photos.length);
      setPhotos((current) => [...current, ...picked]);
    } catch {
      setPhotoError(true);
    } finally {
      setPicking(false);
    }
  };

  return (
    <Card>
      <Field
        label="Какво е свършено"
        value={comment}
        onChangeText={setComment}
        multiline
        maxLength={1000}
        placeholder="Старите тръби са махнати, утре слагаме новите."
        error={fieldError(send.error, 'comment')}
      />
      <View style={styles.photos}>
        {photos.map((uri, index) => (
          <View key={uri} style={styles.photo}>
            <Image source={{ uri }} style={styles.image} accessibilityLabel={`Избрана снимка ${index + 1}`} />
            <Pressable
              accessibilityRole="button"
              accessibilityLabel={`Махни снимка ${index + 1}`}
              disabled={send.isPending}
              hitSlop={8}
              onPress={() => setPhotos((current) => current.filter((photo) => photo !== uri))}
              style={styles.remove}
            >
              <Ionicons name="close" size={16} color={colors.surface} />
            </Pressable>
          </View>
        ))}
        {photos.length < MAX_PHOTOS ? (
          <Pressable
            accessibilityRole="button"
            accessibilityLabel="Добави снимки"
            disabled={picking || send.isPending}
            onPress={() => void addPhotos()}
            style={({ pressed }) => [styles.photo, styles.add, pressed && { backgroundColor: colors.primarySoft }]}
          >
            {picking ? (
              <ActivityIndicator color={colors.primary} />
            ) : (
              <>
                <Ionicons name="camera" size={24} color={colors.primary} />
                <Text variant="small" style={styles.addText}>
                  {photos.length === 0 ? 'Снимки' : `${photos.length} от ${MAX_PHOTOS}`}
                </Text>
              </>
            )}
          </Pressable>
        ) : null}
      </View>
      {photoError ? <Notice tone="danger">Снимката не може да се отвори. Избери JPEG или PNG.</Notice> : null}
      <ErrorNotice error={send.error} />
      <Button
        label="Пусни ъпдейт"
        icon="send"
        onPress={() => send.mutate()}
        loading={send.isPending}
        disabled={!comment.trim() || picking}
      />
    </Card>
  );
}

function Photo({ jobId, photoId, full = false }: { jobId: number; photoId: number; full?: boolean }) {
  const photo = usePhoto(jobId, photoId);
  if (photo.isError) {
    return (
      <View style={styles.center}>
        <Ionicons name="image-outline" size={26} color={full ? colors.onDark : colors.muted} />
        <Text variant="small" style={full && { color: colors.onDark }}>
          Не се зареди
        </Text>
      </View>
    );
  }
  if (!photo.data) {
    return (
      <View style={styles.center}>
        <ActivityIndicator color={full ? colors.surface : colors.primary} />
      </View>
    );
  }
  return (
    <Image
      source={{ uri: photo.data }}
      style={styles.image}
      resizeMode={full ? 'contain' : 'cover'}
      accessibilityLabel="Снимка от обекта"
    />
  );
}

function PhotoViewer({ jobId, photoId, onClose }: { jobId: number; photoId: number; onClose: () => void }) {
  const insets = useSafeAreaInsets();
  return (
    <Modal transparent animationType="fade" onRequestClose={onClose} statusBarTranslucent>
      <View style={[styles.viewer, { paddingTop: insets.top + 12, paddingBottom: insets.bottom + 12 }]}>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel="Затвори снимката"
          onPress={onClose}
          hitSlop={10}
          style={styles.close}
        >
          <Ionicons name="close" size={26} color={colors.surface} />
        </Pressable>
        <View style={styles.fill}>
          <Photo jobId={jobId} photoId={photoId} full />
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  muted: { color: colors.muted },
  header: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  photos: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  photo: {
    width: 96,
    height: 96,
    overflow: 'hidden',
    borderRadius: radius.medium,
    backgroundColor: colors.sunken,
  },
  image: { width: '100%', height: '100%' },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 4 },
  add: {
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
    borderWidth: 1.5,
    borderStyle: 'dashed',
    borderColor: colors.sky,
  },
  addText: { color: colors.primaryPressed },
  remove: {
    position: 'absolute',
    top: 6,
    right: 6,
    width: 26,
    height: 26,
    borderRadius: 13,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.night,
  },
  viewer: { flex: 1, gap: 12, paddingHorizontal: 12, backgroundColor: 'rgba(7, 28, 77, 0.96)' },
  close: {
    alignSelf: 'flex-end',
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(255, 255, 255, 0.14)',
  },
});
