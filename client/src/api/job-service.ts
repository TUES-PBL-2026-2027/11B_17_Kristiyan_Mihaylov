import { request } from './http';
import { readPhoto } from './upload';
import type {
  AvailableCompany,
  Job,
  JobAssignment,
  JobRequest,
  JobStatus,
  JobUpdate,
  Offer,
  ServiceType,
  UpdateStats,
} from './types';

export type NewJobRequest = {
  companyId: number;
  workerId: number;
  inspectionAt: string;
  title: string;
  description: string;
  city: string;
  address: string;
  desiredDeadline: string;
};

export type NewOffer = { price: number; description: string; deadline: string; updateIntervalDays: number };

async function updateForm(comment: string, photos: string[]): Promise<FormData> {
  const form = new FormData();
  form.append('comment', comment);
  const files = await Promise.all(photos.map(readPhoto));
  files.forEach((file, index) => form.append('photos', file, `photo-${index + 1}.jpg`));
  return form;
}

export const jobService = {
  availableCompanies: (query: { serviceType: ServiceType; city: string; inspectionAt: string }) =>
    request<AvailableCompany[]>('GET', '/job-requests/available-companies', { query }),
  createRequest: (body: NewJobRequest) => request<JobRequest>('POST', '/job-requests', { body }),
  requestById: (id: number) => request<JobRequest>('GET', `/job-requests/${id}`),
  myRequests: () => request<JobRequest[]>('GET', '/job-requests/my'),
  myInspections: () => request<JobRequest[]>('GET', '/job-requests/inspections'),
  companyRequests: (companyId: number) => request<JobRequest[]>('GET', '/job-requests', { query: { companyId } }),
  cancelRequest: (id: number) => request<void>('POST', `/job-requests/${id}/cancel`),
  declineRequest: (id: number) => request<void>('POST', `/job-requests/${id}/decline`),
  requestOffers: (id: number) => request<Offer[]>('GET', `/job-requests/${id}/offers`),
  companyOffers: (companyId: number) => request<Offer[]>('GET', '/offers', { query: { companyId } }),
  createOffer: (id: number, body: NewOffer) => request<Offer>('POST', `/job-requests/${id}/offers`, { body }),
  acceptOffer: (id: number) => request<Job>('POST', `/offers/${id}/accept`),
  rejectOffer: (id: number) => request<Offer>('POST', `/offers/${id}/reject`),
  jobById: (id: number) => request<Job>('GET', `/jobs/${id}`),
  myJobs: () => request<Job[]>('GET', '/jobs/my'),
  assignedJobs: () => request<Job[]>('GET', '/jobs/assigned'),
  companyJobs: (companyId: number) => request<Job[]>('GET', '/jobs', { query: { companyId } }),
  changeStatus: (id: number, status: JobStatus) => request<Job>('PATCH', `/jobs/${id}/status`, { body: { status } }),
  jobUpdates: (id: number) => request<JobUpdate[]>('GET', `/jobs/${id}/updates`),
  createUpdate: async (id: number, comment: string, photos: string[]) =>
    request<JobUpdate>('POST', `/jobs/${id}/updates`, { body: await updateForm(comment, photos) }),
  updatePhoto: (id: number, photoId: number) =>
    request<string>('GET', `/jobs/${id}/updates/photos/${photoId}`, { image: true }),
  updateStats: (companyId: number) => request<UpdateStats>('GET', '/jobs/update-stats', { query: { companyId } }),
  jobWorkers: (id: number) => request<JobAssignment[]>('GET', `/jobs/${id}/workers`),
  assignWorker: (id: number, workerId: number) =>
    request<JobAssignment>('POST', `/jobs/${id}/workers`, { body: { workerId } }),
  removeWorker: (id: number, workerId: number) => request<void>('DELETE', `/jobs/${id}/workers/${workerId}`),
};
