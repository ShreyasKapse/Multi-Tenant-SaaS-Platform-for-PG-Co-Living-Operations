import api from "./axios";
import type { Room } from "./rooms";

export interface Tenant {
  id: number;
  fullName: string;
  phone: string;
  email: string;
  aadharNumber: string;
  room: Room;
  bed?: string;
  monthlyRent?: number;
  securityDeposit?: number;
  joiningDate?: string;
  status?: string;
  tenantId?: number;
  userId?: number;
  roomId?: number;
  pgId?: number;
  ownerId?: number;
}

export interface TenantRequest {
  roomId: number;
  fullName: string;
  phone: string;
  email: string;
  aadharNumber?: string;
  bed: string;
  monthlyRent: number;
  securityDeposit: number;
  joiningDate: string;
  password?: string;
  status?: string;
}

export interface Page<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number; // current page index
  size: number;
}

export const tenantApi = {
  listByRoom: (roomId: number) => api.get<Tenant[]>(`/tenants/room/${roomId}`).then((r) => r.data),

  listAll: (page: number, size: number, sort = "fullName") =>
    api.get<Page<Tenant>>("/tenants", { params: { page, size, sort } }).then((r) => r.data),

  search: (keyword: string) =>
    api.get<Tenant[]>("/tenants/search", { params: { keyword } }).then((r) => r.data),

  getById: (id: number) => api.get(`/tenants/${id}`).then((r) => r.data.data as Tenant),

  create: (data: TenantRequest) => api.post<string>("/tenants", data).then((r) => r.data),

  update: (id: number, data: TenantRequest) => api.put(`/tenants/${id}`, data).then((r) => r.data),

  remove: (id: number) => api.delete(`/tenants/${id}`).then((r) => r.data),

  getMe: () => api.get("/tenants/me").then((r) => r.data.data as TenantDashboardResponse),
};

export interface TenantDashboardResponse {
  tenantId: number;
  fullName: string;
  email: string;
  phone: string;
  bed: string;
  pgId: number;
  pgName: string;
  pgAddress: string;
  roomId: number;
  roomNumber: string;
  monthlyRent: number;
  securityDeposit: number;
  joiningDate: string;
  status: string;
  lastPaymentMonth: string;
  lastPaymentYear: number;
  paymentStatus: string;
  ownerName: string;
  ownerContact: string;
}
