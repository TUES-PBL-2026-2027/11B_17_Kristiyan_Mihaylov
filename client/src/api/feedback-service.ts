import { request } from './http';
import type { CompanyRating, Review } from './types';

export const feedbackService = {
  create: (body: { jobId: number; rating: number; comment: string | null }) =>
    request<Review>('POST', '/reviews', { body }),
  mine: () => request<Review[]>('GET', '/reviews/my'),
  byCompany: (companyId: number) => request<Review[]>('GET', '/reviews', { query: { companyId } }),
  rating: (companyId: number) => request<CompanyRating>('GET', '/reviews/rating', { query: { companyId } }),
};
