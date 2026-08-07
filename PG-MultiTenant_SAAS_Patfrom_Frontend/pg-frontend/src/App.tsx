import { type ReactNode } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import Login from "./pages/Login";
import Register from "./pages/Register";
import Dashboard from "./pages/Dashboard";
import Pgs from "./pages/Pgs";
import Rooms from "./pages/Rooms";
import Tenants from "./pages/Tenants";
import Payments from "./pages/Payments";
import Users from "./pages/Users";
import TenantDashboard from "./pages/TenantDashboard";
import Complaints from "./pages/Complaints";
import Profile from "./pages/Profile";
import Reports from "./pages/Reports";
import AiChat from "./pages/AiChat";
import { ProtectedRoute } from "./routes/ProtectedRoute";
import { AppShell } from "./layout/AppShell";
import Home from "./pages/Home";
import { useAuth } from "./context/AuthContext";

function withShell(children: ReactNode, allowedRoles?: (
  | "SUPER_ADMIN"
  | "OWNER"
  | "PROPERTY_MANAGER"
  | "WARDEN"
  | "SECURITY"
  | "HOUSEKEEPING"
  | "TENANT"
)[]) {
  return (
    <ProtectedRoute allowedRoles={allowedRoles}>
      <AppShell>{children}</AppShell>
    </ProtectedRoute>
  );
}

// Redirects users visiting "/dashboard" based on their role
function DashboardRedirect() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  
  if (user.role === "TENANT") {
    return <Navigate to="/tenant/dashboard" replace />;
  }
  return <Navigate to="/owner/dashboard" replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />

      {/* Role-based dashboard landing */}
      <Route path="/dashboard" element={<ProtectedRoute><DashboardRedirect /></ProtectedRoute>} />
      
      {/* Specific Dashboard views */}
      <Route 
        path="/owner/dashboard" 
        element={withShell(<Dashboard />, ["SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN"])} 
      />
      <Route 
        path="/tenant/dashboard" 
        element={withShell(<TenantDashboard />, ["TENANT"])} 
      />

      {/* Other pages */}
      <Route path="/pgs" element={withShell(<Pgs />, ["SUPER_ADMIN", "OWNER"])} />
      <Route path="/rooms" element={withShell(<Rooms />, ["SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN"])} />
      <Route path="/tenants" element={withShell(<Tenants />, ["SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN"])} />
      <Route path="/payments" element={withShell(<Payments />)} /> {/* Accessible by both (view own vs all) */}
      <Route path="/complaints" element={withShell(<Complaints />)} /> {/* Accessible by both (raise vs resolve) */}
      <Route path="/profile" element={withShell(<Profile />, ["TENANT"])} />
      <Route path="/reports" element={withShell(<Reports />, ["SUPER_ADMIN", "OWNER"])} />
      <Route path="/users" element={withShell(<Users />, ["SUPER_ADMIN"])} />
      <Route path="/ai-chat" element={withShell(<AiChat />)} />

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
