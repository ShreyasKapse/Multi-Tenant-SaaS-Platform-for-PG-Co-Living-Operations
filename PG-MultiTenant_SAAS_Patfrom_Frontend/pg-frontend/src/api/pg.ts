import api from "./axios";

export interface Pg {
  id: number;
  name: string;
  address: string;
  city: string;
  state: string;
  pincode: string;
}

export interface PgRequest {
  name: string;
  address: string;
  city: string;
  state: string;
  pincode: string;
}

export const pgApi = {
  list: () => api.get<Pg[]>("/pg").then((r) => r.data),

  getById: (id: number) => api.get(`/pg/${id}`).then((r) => r.data.data as Pg),

  create: (data: PgRequest) => api.post<string>("/pg", data).then((r) => r.data),

  update: (id: number, data: PgRequest) => api.put(`/pg/${id}`, data).then((r) => r.data),

  remove: (id: number) => api.delete(`/pg/${id}`).then((r) => r.data),
};
