const weekdays = ['нд', 'пн', 'вт', 'ср', 'чт', 'пт', 'сб'];
const months = ['яну', 'фев', 'март', 'апр', 'май', 'юни', 'юли', 'авг', 'сеп', 'окт', 'ное', 'дек'];

const pad = (value: number) => String(value).padStart(2, '0');

export const weekday = (date: Date) => weekdays[date.getDay()];
export const dayAndMonth = (date: Date) => `${date.getDate()} ${months[date.getMonth()]}`;
export const time = (date: Date) => `${pad(date.getHours())}:${pad(date.getMinutes())}`;
export const isoDate = (date: Date) => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;

export function dateTime(value: string): string {
  const date = new Date(value);
  return `${weekday(date)}, ${dayAndMonth(date)}, ${time(date)}`;
}

export function calendarDate(value: string): string {
  const [year, month, day] = value.slice(0, 10).split('-').map(Number);
  return `${day} ${months[month - 1]} ${year}`;
}

export function daysFromToday(days: number): Date {
  const date = new Date();
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + days);
}

export const price = (value: number) => `${value.toFixed(2).replace('.', ',')} €`;

export const updateInterval = (days: number) =>
  days === 1 ? 'всеки ден' : days === 7 ? 'всяка седмица' : `на всеки ${days} дни`;

export const reviewCount = (count: number) => (count === 1 ? '1 оценка' : `${count} оценки`);

export const companyCount = (count: number) => (count === 1 ? '1 фирма' : `${count} фирми`);

export const decimal = (value: number) => value.toFixed(1).replace('.', ',');

export const initials = (name: string) =>
  name
    .split(/[^\p{L}\p{N}]+/u)
    .filter(Boolean)
    .slice(0, 2)
    .map((word) => word[0].toUpperCase())
    .join('');
