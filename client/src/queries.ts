import { keepPreviousData, useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '@/api/errors';
import { companyService } from '@/api/company-service';
import { feedbackService } from '@/api/feedback-service';
import { notificationService } from '@/api/notification-service';
import { jobService } from '@/api/job-service';
import type { Company, CompanyRole, Job, JobRequest, ServiceType } from '@/api/types';
import { useSession } from '@/session';

export type Membership = { company: Company; role: CompanyRole };

export const shouldRetry = (failures: number, error: Error) =>
  failures < 2 && error instanceof ApiError && (error.status === 0 || error.status >= 500);

export function useAction<Input = void, Output = unknown>(
  action: (input: Input) => Promise<Output>,
  onDone?: (output: Output) => void,
) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: action,
    onSuccess: (output) => {
      void queryClient.invalidateQueries();
      onDone?.(output);
    },
  });
}

export function useMemberships() {
  const { user } = useSession();
  return useQuery({
    queryKey: ['memberships', user?.id],
    enabled: !!user,
    queryFn: async (): Promise<Membership[]> => {
      const companies = await companyService.mine();
      return Promise.all(
        companies.map(async (company) => ({
          company,
          role: (await companyService.member(company.id, user!.id)).role,
        })),
      );
    },
  });
}

export const isMember = (memberships: Membership[] | undefined, companyId: number) =>
  !!memberships?.some(({ company }) => company.id === companyId);

export const canManage = (memberships: Membership[] | undefined, companyId: number | undefined) =>
  !!memberships?.some(({ company, role }) => company.id === companyId && role !== 'WORKER');

export const useCompany = (companyId: number) =>
  useQuery({ queryKey: ['company', companyId], queryFn: () => companyService.byId(companyId), enabled: companyId > 0 });

export const useCompanyWorkers = (companyId: number) =>
  useQuery({
    queryKey: ['company-workers', companyId],
    queryFn: () => companyService.workers(companyId),
    enabled: companyId > 0,
  });

export const useCompanyMembers = (companyId: number) =>
  useQuery({ queryKey: ['company-members', companyId], queryFn: () => companyService.members(companyId) });

export const useCompanyInvitations = (companyId: number) =>
  useQuery({ queryKey: ['company-invitations', companyId], queryFn: () => companyService.invitations(companyId) });

export const useMyInvitations = () => useQuery({ queryKey: ['my-invitations'], queryFn: companyService.myInvitations });

export const useCompanyRating = (companyId: number) =>
  useQuery({ queryKey: ['company-rating', companyId], queryFn: () => feedbackService.rating(companyId) });

export const useCompanyReviews = (companyId: number) =>
  useQuery({ queryKey: ['company-reviews', companyId], queryFn: () => feedbackService.byCompany(companyId) });

export const useMyReviews = (enabled = true) =>
  useQuery({ queryKey: ['my-reviews'], queryFn: feedbackService.mine, enabled });

export const useMyRequests = () => useQuery({ queryKey: ['my-requests'], queryFn: jobService.myRequests });

export const useMyJobs = (enabled = true) => useQuery({ queryKey: ['my-jobs'], queryFn: jobService.myJobs, enabled });

export const useMyInspections = () => useQuery({ queryKey: ['my-inspections'], queryFn: jobService.myInspections });

export const useAssignedJobs = (enabled = true) =>
  useQuery({ queryKey: ['assigned-jobs'], queryFn: jobService.assignedJobs, enabled });

export const useCompanyRequests = (companyId: number) =>
  useQuery({ queryKey: ['company-requests', companyId], queryFn: () => jobService.companyRequests(companyId) });

export const useCompanyJobs = (companyId: number, enabled = true) =>
  useQuery({ queryKey: ['company-jobs', companyId], queryFn: () => jobService.companyJobs(companyId), enabled });

export const useJobRequest = (id: number) =>
  useQuery({ queryKey: ['job-request', id], queryFn: () => jobService.requestById(id) });

export const useJob = (id: number) => useQuery({ queryKey: ['job', id], queryFn: () => jobService.jobById(id) });

export const useJobWorkers = (id: number) =>
  useQuery({ queryKey: ['job-workers', id], queryFn: () => jobService.jobWorkers(id) });

export const isUpdateOverdue = ({ status, nextUpdateDue }: Job) =>
  status === 'IN_PROGRESS' && !!nextUpdateDue && new Date(nextUpdateDue) < new Date();

export const useJobUpdates = (id: number) =>
  useQuery({ queryKey: ['job-updates', id], queryFn: () => jobService.jobUpdates(id) });

export const usePhoto = (jobId: number, photoId: number) =>
  useQuery({
    queryKey: ['photo', jobId, photoId],
    queryFn: () => jobService.updatePhoto(jobId, photoId),
    staleTime: 'static',
  });

export const useUpdateStats = (companyId: number) =>
  useQuery({ queryKey: ['update-stats', companyId], queryFn: () => jobService.updateStats(companyId) });

export const notificationsKey = ['notifications'];
export const unreadCountKey = [...notificationsKey, 'unread-count'];

export const useNotifications = () =>
  useQuery({ queryKey: [...notificationsKey, 'list'], queryFn: notificationService.mine });

export const useUnreadCount = () =>
  useQuery({ queryKey: unreadCountKey, queryFn: notificationService.unreadCount, refetchInterval: 30000 });

export const useCompanies = (serviceType?: ServiceType) =>
  useQuery({
    queryKey: ['companies', serviceType],
    queryFn: () => companyService.search({ serviceType }),
    placeholderData: keepPreviousData,
  });

export const useAvailableCompanies = (
  search: { serviceType: ServiceType; city: string; inspectionAt: string } | null,
) =>
  useQuery({
    queryKey: ['available-companies', search],
    queryFn: () => jobService.availableCompanies(search!),
    enabled: !!search,
    staleTime: 0,
  });

export const useRatings = (companyIds: number[]) =>
  useQueries({
    queries: companyIds.map((companyId) => ({
      queryKey: ['company-rating', companyId],
      queryFn: () => feedbackService.rating(companyId),
    })),
    combine: (results) => new Map(results.flatMap(({ data }) => (data ? [[data.companyId, data] as const] : []))),
  });

export type Order = { request: JobRequest; job?: Job; done: number; active: boolean };

export function useOrders() {
  const requests = useMyRequests();
  const jobs = useMyJobs();
  const reviews = useMyReviews();
  const data =
    requests.data &&
    jobs.data &&
    requests.data.map((request): Order => {
      const job = jobs.data.find(({ jobRequestId }) => jobRequestId === request.id);
      if (job) {
        const reviewed = !!reviews.data?.some(({ jobId }) => jobId === job.id);
        return {
          request,
          job,
          done: job.status === 'COMPLETED' ? (reviewed ? 4 : 3) : 2,
          active:
            job.status === 'SCHEDULED' || job.status === 'IN_PROGRESS' || (job.status === 'COMPLETED' && !reviewed),
        };
      }
      return {
        request,
        done: new Date(request.inspectionAt) <= new Date() ? 1 : 0,
        active: request.status === 'OPEN',
      };
    });
  return {
    data,
    error: requests.error ?? jobs.error,
    refetch: () => Promise.all([requests.refetch(), jobs.refetch(), reviews.refetch()]),
  };
}
