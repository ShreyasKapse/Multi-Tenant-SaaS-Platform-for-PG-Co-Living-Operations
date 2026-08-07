import api from "./axios";
import type { Pg } from "./pg";

export interface Room {
  id: number;
  roomNumber: string;
  capacity: number;
  occupied: number;
  rent: number;
  pg: Pg;
}

export interface RoomRequest {
  pgId: number;
  roomNumber: string;
  capacity: number;
  rent: number;
}

export const roomApi = {
  listByPg: (pgId: number) => api.get<Room[]>(`/rooms/pg/${pgId}`).then((r) => r.data),

  getById: (id: number) => api.get(`/rooms/${id}`).then((r) => r.data.data as Room),

  create: (data: RoomRequest) => api.post<string>("/rooms", data).then((r) => r.data),

  update: (id: number, data: RoomRequest) => api.put(`/rooms/${id}`, data).then((r) => r.data),

  remove: (id: number) => api.delete(`/rooms/${id}`).then((r) => r.data),
};
