import { api } from './client';
import type {
  AdminUserResponse,
  BatchRequest,
  BatchResponse,
  EventRequest,
  EventResponse,
  RegistrationResponse,
  TokenResponse,
} from './types';

const data = <T,>(promise: Promise<{ data: T }>) => promise.then((response) => response.data);

export const authApi = {
  login: (email: string, password: string) => data(api.post<TokenResponse>('/auth/login', { email, password })),
  register: (name: string, email: string, password: string) =>
    data(api.post('/auth/register', { name, email, password })),
  logout: (refreshToken: string) => api.post('/auth/logout', { refreshToken }),
};

export const eventsApi = {
  listPublished: () => data(api.get<EventResponse[]>('/events')),
  listMine: () => data(api.get<EventResponse[]>('/events/mine')),
  get: (id: number) => data(api.get<EventResponse>(`/events/${id}`)),
  create: (body: EventRequest) => data(api.post<EventResponse>('/events', body)),
  update: (id: number, body: EventRequest) => data(api.put<EventResponse>(`/events/${id}`, body)),
  publish: (id: number) => data(api.post<EventResponse>(`/events/${id}/publish`)),
  cancel: (id: number) => api.delete(`/events/${id}`),
};

export const batchesApi = {
  list: (eventId: number) => data(api.get<BatchResponse[]>(`/events/${eventId}/batches`)),
  create: (eventId: number, body: BatchRequest) => data(api.post<BatchResponse>(`/events/${eventId}/batches`, body)),
  update: (eventId: number, id: number, body: BatchRequest) =>
    data(api.put<BatchResponse>(`/events/${eventId}/batches/${id}`, body)),
  remove: (eventId: number, id: number) => api.delete(`/events/${eventId}/batches/${id}`),
};

export const registrationsApi = {
  register: (eventId: number) => data(api.post<RegistrationResponse>(`/events/${eventId}/registrations`)),
  listMine: () => data(api.get<RegistrationResponse[]>('/users/me/registrations')),
  cancel: (id: number) => api.delete(`/registrations/${id}`),
};

export const adminApi = {
  listUsers: () => data(api.get<AdminUserResponse[]>('/admin/users')),
  ban: (id: number) => api.put(`/admin/users/${id}/ban`),
};
