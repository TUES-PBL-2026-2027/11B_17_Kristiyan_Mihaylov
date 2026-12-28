export type ServiceType =
  | 'CAR_SERVICE'
  | 'PLUMBING'
  | 'ELECTRICAL'
  | 'RENOVATION'
  | 'PAINTING'
  | 'CARPENTRY'
  | 'ROOFING'
  | 'HVAC'
  | 'CLEANING'
  | 'OTHER';
export type PlatformRole = 'USER' | 'ADMIN';
export type CompanyRole = 'OWNER' | 'MANAGER' | 'WORKER';
export type CompanyStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED';
export type JobRequestStatus = 'OPEN' | 'ACCEPTED' | 'CANCELLED' | 'DECLINED';
export type OfferStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type JobStatus = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';

export type User = {
  id: number;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  email: string;
  role: PlatformRole;
  systemAdmin: boolean;
};

export type Admin = Pick<User, 'id' | 'firstName' | 'lastName' | 'email' | 'systemAdmin'>;

export type AuthResponse = { accessToken: string; refreshToken: string; user: User };

export type Company = {
  id: number;
  companyName: string;
  EIK: string;
  serviceType: ServiceType;
  description: string | null;
  phoneNumber: string;
  city: string;
  status: CompanyStatus;
  rejectionReason: string | null;
};

export type CompanyMember = {
  id: number;
  companyId: number;
  userId: number;
  role: CompanyRole;
  displayName: string | null;
};

export type Invitation = {
  id: number;
  companyId: number;
  companyName: string;
  role: CompanyRole;
  displayName: string;
  createdAt: string;
};

export type Worker = { userId: number; displayName: string };

export type CompanyWorkers = {
  companyId: number;
  companyName: string;
  city: string;
  serviceType: ServiceType;
  workers: Worker[];
};

export type AvailableCompany = {
  companyId: number;
  companyName: string;
  city: string;
  availableWorkers: Worker[];
};

export type JobRequest = {
  id: number;
  clientId: number;
  clientName: string;
  clientPhone: string;
  companyId: number;
  workerId: number;
  inspectionAt: string;
  title: string;
  description: string;
  serviceType: ServiceType;
  city: string;
  address: string;
  status: JobRequestStatus;
  desiredDeadline: string;
  createdAt: string;
};

export type Offer = {
  id: number;
  jobRequestId: number;
  companyId: number;
  price: number;
  description: string;
  deadline: string;
  updateIntervalDays: number;
  status: OfferStatus;
};

export type Job = {
  id: number;
  jobRequestId: number;
  offerId: number;
  clientId: number;
  clientName: string;
  clientPhone: string;
  companyId: number;
  title: string;
  city: string;
  address: string;
  price: number;
  deadline: string;
  status: JobStatus;
  updateIntervalDays: number;
  nextUpdateDue: string | null;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
};

export type JobUpdate = {
  id: number;
  jobId: number;
  authorId: number;
  comment: string;
  photos: { id: number; contentType: string }[];
  late: boolean;
  createdAt: string;
};

export type UpdateStats = { companyId: number; onTimePercent: number | null; total: number };

export type JobAssignment = { id: number; jobId: number; workerId: number };

export type Review = {
  id: number;
  jobId: number;
  companyId: number;
  clientId: number;
  rating: number;
  comment: string | null;
  createdAt: string;
};

export type NotificationType =
  'INSPECTION_BOOKED' | 'OFFER_RECEIVED' | 'OFFER_ACCEPTED' | 'UPDATE_POSTED' | 'JOB_STARTED' | 'JOB_COMPLETED';

export type Notification = {
  id: number;
  type: NotificationType;
  jobRequestId: number;
  jobId: number | null;
  read: boolean;
  createdAt: string;
};

export type CompanyRating = { companyId: number; averageRating: number | null; reviewCount: number };
