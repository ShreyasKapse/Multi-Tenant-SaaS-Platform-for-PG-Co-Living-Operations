import api from "./axios";
import type { Tenant } from "./tenants";

export type PaymentMethod = "CASH" | "MANUAL" | "ONLINE";

export interface Payment {
  id: number;
  month: string;
  year: number;
  amount: number;
  status: string;
  paymentDate: string | null;
  paymentMethod: PaymentMethod | null;
  razorpayOrderId: string | null;
  razorpayPaymentId: string | null;
  tenant: Tenant;
}

export interface PaymentRequest {
  tenantId: number;
  month: string;
  year: number;
  amount: number;
}

export const paymentApi = {
  listByTenant: (tenantId: number) => api.get<Payment[]>(`/payments/tenant/${tenantId}`).then((r) => r.data),

  getById: (id: number) => api.get(`/payments/${id}`).then((r) => r.data.data as Payment),

  create: (data: PaymentRequest) => api.post<string>("/payments", data).then((r) => r.data),

  update: (id: number, data: PaymentRequest) => api.put(`/payments/${id}`, data).then((r) => r.data),

  remove: (id: number) => api.delete(`/payments/${id}`).then((r) => r.data),

  listMyPayments: () => api.get("/payments/me").then((r) => r.data.data as Payment[]),

  generateRent: (month: string, year: number) => api.post("/payments/generate", { month, year }).then((r) => r.data),

  listPending: () => api.get("/payments/pending").then((r) => r.data.data as Payment[]),
};
