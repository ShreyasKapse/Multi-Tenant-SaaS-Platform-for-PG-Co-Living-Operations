import api from "./axios";

export interface DashboardStats {
  totalPgs: number;
  totalRooms: number;
  totalTenants: number;
  occupiedRooms: number;
  vacantRooms: number;
  totalRentCollected: number;
}

export const dashboardApi = {
  get: () => api.get<DashboardStats>("/dashboard").then((r) => r.data),
};
