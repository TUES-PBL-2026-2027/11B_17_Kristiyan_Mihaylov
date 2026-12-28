import type { Ionicons } from '@expo/vector-icons';
import type { ComponentProps } from 'react';
import type {
  CompanyRole,
  CompanyStatus,
  JobRequestStatus,
  JobStatus,
  NotificationType,
  ServiceType,
} from '@/api/types';

export type IconName = ComponentProps<typeof Ionicons>['name'];
export type Tone = 'neutral' | 'primary' | 'progress' | 'danger';

export const services: { type: ServiceType; label: string; hint: string; icon: IconName }[] = [
  { type: 'PLUMBING', label: 'ВиК', hint: 'Течове, сифони, тръби', icon: 'water' },
  { type: 'ELECTRICAL', label: 'Електро', hint: 'Табла, контакти, лампи', icon: 'flash' },
  { type: 'CAR_SERVICE', label: 'Автосервиз', hint: 'Преглед и поправка', icon: 'car' },
  { type: 'RENOVATION', label: 'Ремонт', hint: 'Плочки, гипс, замазки', icon: 'hammer' },
  { type: 'PAINTING', label: 'Боядисване', hint: 'Стени, тавани, фасади', icon: 'color-palette' },
  { type: 'CARPENTRY', label: 'Дърводелство', hint: 'Врати, мебели, подове', icon: 'cube' },
  { type: 'ROOFING', label: 'Покриви', hint: 'Керемиди, улуци, течове', icon: 'home' },
  { type: 'HVAC', label: 'Климатици', hint: 'Монтаж и профилактика', icon: 'snow' },
  { type: 'CLEANING', label: 'Почистване', hint: 'След ремонт и основно', icon: 'sparkles' },
  { type: 'OTHER', label: 'Друго', hint: 'Всичко останало', icon: 'build' },
];

export const serviceInfo = (type: ServiceType) =>
  services.find((service) => service.type === type) ?? services[services.length - 1];
export const serviceLabel = (type: ServiceType) => serviceInfo(type).label;

export const roleLabels: Record<CompanyRole, string> = {
  OWNER: 'Собственик',
  MANAGER: 'Мениджър',
  WORKER: 'Майстор',
};

export const companyStatusLabels: Record<CompanyStatus, { label: string; tone: Tone }> = {
  PENDING: { label: 'Чака одобрение', tone: 'progress' },
  APPROVED: { label: 'Одобрена', tone: 'primary' },
  REJECTED: { label: 'Отказана', tone: 'danger' },
  SUSPENDED: { label: 'Спряна', tone: 'danger' },
};

export const notificationInfo: Record<NotificationType, { title: string; icon: IconName }> = {
  INSPECTION_BOOKED: { title: 'Имаш нов оглед', icon: 'calendar' },
  OFFER_RECEIVED: { title: 'Получи цена за ремонта', icon: 'pricetag' },
  OFFER_ACCEPTED: { title: 'Клиентът прие цената', icon: 'checkmark-circle' },
  UPDATE_POSTED: { title: 'Има нов ъпдейт от обекта', icon: 'images' },
  JOB_STARTED: { title: 'Ремонтът започна', icon: 'hammer' },
  JOB_COMPLETED: { title: 'Ремонтът е завършен', icon: 'star' },
};

export const jobStatusLabels: Record<JobStatus, { label: string; tone: Tone }> = {
  SCHEDULED: { label: 'Предстои', tone: 'progress' },
  IN_PROGRESS: { label: 'В работа', tone: 'progress' },
  COMPLETED: { label: 'Завършен', tone: 'primary' },
  CANCELLED: { label: 'Отказан', tone: 'danger' },
};

export function requestStatusLabel(status: JobRequestStatus, inspectionAt: string): { label: string; tone: Tone } {
  switch (status) {
    case 'OPEN':
      return new Date(inspectionAt) > new Date()
        ? { label: 'Запазен оглед', tone: 'progress' }
        : { label: 'След оглед', tone: 'progress' };
    case 'ACCEPTED':
      return { label: 'Приета цена', tone: 'primary' };
    case 'CANCELLED':
      return { label: 'Отменена', tone: 'neutral' };
    case 'DECLINED':
      return { label: 'Отказана от фирмата', tone: 'danger' };
  }
}
