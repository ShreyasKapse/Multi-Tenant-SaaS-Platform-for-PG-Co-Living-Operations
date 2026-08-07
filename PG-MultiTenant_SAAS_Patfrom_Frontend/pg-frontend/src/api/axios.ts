import axios from "axios";

const configuredBaseUrl = (import.meta.env.VITE_API_BASE_URL || "/api").trim();
const normalizedBaseUrl = configuredBaseUrl.endsWith("/api")
  ? configuredBaseUrl
  : `${configuredBaseUrl.replace(/\/$/, "")}/api`;

const api = axios.create({
  baseURL: normalizedBaseUrl,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("pg_token");

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem("pg_token");
      localStorage.removeItem("pg_user");

      // Avoid clobbering a fresh login attempt that itself returned 401
      // (wrong password) — only force a redirect if we *had* a session.
      if (window.location.pathname !== "/login") {
        window.location.href = "/login";
      }
    }

    return Promise.reject(error);
  }
);

export default api;
