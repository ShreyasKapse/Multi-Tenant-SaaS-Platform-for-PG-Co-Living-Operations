import api from "./axios";
import type { UserRole } from "../context/AuthContext";

export interface AdminUser {
  id: number;
  fullName: string;
  email: string;
  mobile: string;
  role: UserRole;
}

export interface UserUpdateRequest {
  fullName: string;
  mobile: string;
  role: UserRole;
}

export interface Page<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
}

export const userApi = {
  list: (page: number, size: number) =>
    api.get<Page<AdminUser>>("/users", { params: { page, size } }).then((r) => r.data),

  update: (id: number, data: UserUpdateRequest) => api.put(`/users/${id}`, data).then((r) => r.data),

  remove: (id: number) => api.delete(`/users/${id}`).then((r) => r.data),
};
