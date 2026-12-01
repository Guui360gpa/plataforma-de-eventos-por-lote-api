// Espelham os DTOs do backend (pacote dto).

export type Role = 'ADMIN' | 'ORGANIZER' | 'PARTICIPANT';
export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELED';
export type RegistrationStatus = 'CONFIRMED' | 'CANCELED';

export interface ApiError {
  status: number;
  message: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface EventResponse {
  id: number;
  organizerId: number;
  organizerName: string;
  title: string;
  description: string;
  local: string;
  startDate: string;
  endDate: string;
  status: EventStatus;
}

export interface EventRequest {
  title: string;
  description: string;
  local: string;
  dateStart: string;
  dateEnd: string;
}

export interface BatchResponse {
  id: number;
  eventId: number;
  name: string;
  price: number;
  totQuantity: number;
  totAvailable: number;
  batchOrder: number;
  saleStart: string;
  saleEnd: string;
  onSale: boolean;
}

export interface BatchRequest {
  name: string;
  price: number;
  totQuantity: number;
  batchOrder: number;
  saleStart: string;
  saleEnd: string;
}

export interface RegistrationResponse {
  id: number;
  eventId: number;
  eventTitle: string;
  eventStartDate: string;
  batchId: number;
  batchName: string;
  status: RegistrationStatus;
  createdAt: string;
}

export interface AdminUserResponse {
  id: number;
  name: string;
  email: string;
  role: Role;
  banned: boolean;
}
