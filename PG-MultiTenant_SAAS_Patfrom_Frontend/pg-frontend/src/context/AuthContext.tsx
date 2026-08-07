import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import api from "../api/axios";

export type UserRole =
  | "SUPER_ADMIN"
  | "OWNER"
  | "PROPERTY_MANAGER"
  | "WARDEN"
  | "SECURITY"
  | "HOUSEKEEPING"
  | "TENANT";

export interface CurrentUser {
  id: number;
  fullName: string;
  email: string;
  mobile: string;
  role: UserRole;
}

interface AuthContextValue {
  user: CurrentUser | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (data: {
    fullName: string;
    email: string;
    mobile: string;
    password: string;
    role: UserRole;
  }) => Promise<void>;
  logout: () => Promise<void>;
  getRedirectPath: (role: UserRole) => string;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const fetchCurrentUser = async () => {
    const response = await api.get("/auth/me");
    const currentUser: CurrentUser = response.data.data;

    setUser(currentUser);
    localStorage.setItem("pg_user", JSON.stringify(currentUser));

    return currentUser;
  };

  useEffect(() => {
    const token = localStorage.getItem("pg_token");

    if (!token) {
      setIsLoading(false);
      return;
    }

    fetchCurrentUser()
      .catch(() => {
        localStorage.removeItem("pg_token");
        localStorage.removeItem("pg_user");
        setUser(null);
      })
      .finally(() => setIsLoading(false));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const login = async (email: string, password: string) => {
    const response = await api.post("/auth/login", { email, password });
    const { token } = response.data;

    localStorage.setItem("pg_token", token);

    await fetchCurrentUser();
  };

  const register = async (data: {
    fullName: string;
    email: string;
    mobile: string;
    password: string;
    role: UserRole;
  }) => {
    await api.post("/auth/register", data);
  };

  const logout = async () => {
    try {
      await api.post("/auth/logout");
    } finally {
      localStorage.removeItem("pg_token");
      localStorage.removeItem("pg_user");
      setUser(null);
    }
  };

  const getRedirectPath = (role: UserRole): string => {
    if (role === "TENANT") return "/tenant/dashboard";
    return "/owner/dashboard";
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated: !!user,
        isLoading,
        login,
        register,
        logout,
        getRedirectPath,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);

  if (!context) {
    throw new Error("useAuth must be used within an AuthProvider");
  }

  return context;
}
