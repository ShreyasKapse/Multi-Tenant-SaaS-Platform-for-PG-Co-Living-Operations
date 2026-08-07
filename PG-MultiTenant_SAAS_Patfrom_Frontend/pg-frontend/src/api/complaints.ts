import api from "./axios";

export interface Complaint {
  id: number;
  title: string;
  description: string;
  status: string;
  createdAt: string;
  tenantId: number;
  tenantName: string;
  tenantPhone: string;
  pgName: string;
  roomNumber: string;
}

export interface ComplaintRequest {
  title: string;
  description: string;
}

export const complaintApi = {
  raise: (data: ComplaintRequest) =>
    api.post("/complaints", data).then((r) => r.data),

  listMyComplaints: () =>
    api.get("/complaints").then((r) => r.data.data as Complaint[]),

  listForOwner: () =>
    api.get("/complaints/owner").then((r) => r.data.data as Complaint[]),

  resolve: (id: number) =>
    api.put(`/complaints/${id}/resolve`).then((r) => r.data),
};
