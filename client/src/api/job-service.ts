import { request } from './http';
import type { AvailableCompany, Job, JobAssignment, JobRequest, JobStatus, Offer, ServiceType } from './types';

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

export type NewOffer = { price: number; description: string; deadline: string };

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
  jobWorkers: (id: number) => request<JobAssignment[]>('GET', `/jobs/${id}/workers`),
  assignWorker: (id: number, workerId: number) =>
    request<JobAssignment>('POST', `/jobs/${id}/workers`, { body: { workerId } }),
  removeWorker: (id: number, workerId: number) => request<void>('DELETE', `/jobs/${id}/workers/${workerId}`),
};
