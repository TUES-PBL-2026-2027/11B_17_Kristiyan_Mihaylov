import { Ionicons } from '@expo/vector-icons';
import { useRef, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, View, type ScrollViewInstance } from 'react-native';
import { dayAndMonth, daysFromToday, isoDate, weekday } from '@/format';
import { colors, radius } from '@/theme';
import { Chip, Field, Text } from './ui';

export function DayPicker({
  value,
  onChange,
  days = 21,
}: {
  value: string;
  onChange: (value: string) => void;
  days?: number;
}) {
  const scroll = useRef<ScrollViewInstance>(null);
  const positioned = useRef(false);
  const revealSelected = (x: number) => {
    if (!positioned.current) {
      positioned.current = true;
      scroll.current?.scrollTo({ x: Math.max(0, x - 76), animated: false });
    }
  };

  return (
    <ScrollView ref={scroll} horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.days}>
      {Array.from({ length: days }, (_, index) => daysFromToday(index)).map((date, index) => {
        const iso = isoDate(date);
        const selected = iso === value;
        const color = selected ? colors.surface : colors.ink;
        return (
          <Pressable
            key={iso}
            accessibilityRole="button"
            accessibilityState={{ selected }}
            onPress={() => onChange(iso)}
            onLayout={selected ? ({ nativeEvent }) => revealSelected(nativeEvent.layout.x) : undefined}
            style={[styles.day, selected && styles.selected]}
          >
            <Text variant="small" style={{ color: selected ? colors.surface : colors.muted }}>
              {index === 0 ? 'днес' : weekday(date)}
            </Text>
            <Text variant="strong" style={{ color }}>
              {dayAndMonth(date)}
            </Text>
          </Pressable>
        );
      })}
    </ScrollView>
  );
}

const hours = ['08:00', '10:00', '12:00', '14:00', '16:00', '18:00'];

export function toInspectionTime(day: string, time: string): Date | null {
  const match = /^([01]?\d|2[0-3]):([0-5]\d)$/.exec(time.trim());
  if (!match) {
    return null;
  }
  const [year, month, date] = day.split('-').map(Number);
  return new Date(year, month - 1, date, Number(match[1]), Number(match[2]));
}

export function TimePicker({
  value,
  onChange,
  error,
}: {
  value: string;
  onChange: (value: string) => void;
  error?: string;
}) {
  const [custom, setCustom] = useState(false);
  return (
    <View style={styles.times}>
      <View style={styles.wrap}>
        {hours.map((hour) => (
          <Chip
            key={hour}
            label={hour}
            selected={!custom && hour === value}
            onPress={() => {
              setCustom(false);
              onChange(hour);
            }}
          />
        ))}
        <Chip label="Друг час" selected={custom} onPress={() => setCustom(true)} />
      </View>
      {custom ? (
        <Field
          label="Час"
          value={value}
          onChangeText={onChange}
          placeholder="13:30"
          keyboardType="numbers-and-punctuation"
          maxLength={5}
          error={error}
        />
      ) : error ? (
        <Text variant="small" style={{ color: colors.danger }}>
          {error}
        </Text>
      ) : null}
    </View>
  );
}

export function StarPicker({ value, onChange }: { value: number; onChange: (value: number) => void }) {
  return (
    <View style={styles.stars}>
      {[1, 2, 3, 4, 5].map((star) => (
        <Pressable
          key={star}
          accessibilityRole="button"
          accessibilityLabel={star === 1 ? '1 звезда' : `${star} звезди`}
          accessibilityState={{ selected: star === value }}
          onPress={() => onChange(star)}
          style={styles.star}
        >
          <Ionicons
            name={star <= value ? 'star' : 'star-outline'}
            size={34}
            color={star <= value ? colors.bright : colors.sky}
          />
        </Pressable>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  days: { gap: 8 },
  day: {
    minWidth: 70,
    minHeight: 64,
    borderWidth: 1.5,
    borderColor: colors.line,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 10,
    borderRadius: radius.medium,
    backgroundColor: colors.surface,
  },
  selected: { backgroundColor: colors.primary, borderColor: colors.primary },
  times: { gap: 12 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  stars: { flexDirection: 'row' },
  star: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
});
