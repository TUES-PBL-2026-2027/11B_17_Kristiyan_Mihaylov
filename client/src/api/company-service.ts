import { request } from './http';
import type { Company, CompanyMember, CompanyRole, CompanyWorkers, Invitation, ServiceType } from './types';

export type NewCompany = {
  companyName: string;
  EIK: string;
  serviceType: ServiceType;
  description: string;
  phoneNumber: string;
  city: string;
};

export type CompanyUpdate = Omit<NewCompany, 'companyName' | 'EIK'>;

export const companyService = {
  create: (body: NewCompany) => request<Company>('POST', '/companies', { body }),
  update: (companyId: number, body: CompanyUpdate) => request<Company>('PUT', `/companies/${companyId}`, { body }),
  search: (query: { name?: string; serviceType?: ServiceType }) => request<Company[]>('GET', '/companies', { query }),
  mine: () => request<Company[]>('GET', '/companies/my'),
  byId: (companyId: number) => request<Company>('GET', `/companies/${companyId}`),
  workers: (companyId: number) => request<CompanyWorkers>('GET', `/companies/${companyId}/workers`),
  members: (companyId: number) => request<CompanyMember[]>('GET', `/companies/${companyId}/members`),
  member: (companyId: number, userId: number) =>
    request<CompanyMember>('GET', `/companies/${companyId}/members/${userId}`),
  invite: (companyId: number, body: { email: string; role: CompanyRole }) =>
    request<Invitation>('POST', `/companies/${companyId}/invitations`, { body }),
  invitations: (companyId: number) => request<Invitation[]>('GET', `/companies/${companyId}/invitations`),
  withdrawInvitation: (companyId: number, invitationId: number) =>
    request<void>('DELETE', `/companies/${companyId}/invitations/${invitationId}`),
  myInvitations: () => request<Invitation[]>('GET', '/companies/invitations/my'),
  acceptInvitation: (invitationId: number) =>
    request<CompanyMember>('POST', `/companies/invitations/${invitationId}/accept`),
  declineInvitation: (invitationId: number) => request<void>('POST', `/companies/invitations/${invitationId}/decline`),
  removeMember: (companyId: number, userId: number) =>
    request<void>('DELETE', `/companies/${companyId}/members/${userId}`),
  pending: () => request<Company[]>('GET', '/companies/pending'),
  approve: (companyId: number) => request<Company>('POST', `/companies/${companyId}/approve`),
  reject: (companyId: number, reason: string) =>
    request<Company>('POST', `/companies/${companyId}/reject`, { body: { reason } }),
};
