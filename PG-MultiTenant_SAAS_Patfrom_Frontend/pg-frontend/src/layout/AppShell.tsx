import { type ReactNode } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import { useAuth, type UserRole } from "../context/AuthContext";

interface NavItem {
  label: string;
  to: string;
  roles?: UserRole[]; // omit to show for everyone
}

export function AppShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const navItems: NavItem[] = user?.role === "TENANT"
    ? [
      { label: "Dashboard", to: "/tenant/dashboard" },
      { label: "AI Assistant", to: "/ai-chat" },
      { label: "Payments", to: "/payments" },
      { label: "Complaints", to: "/complaints" },
      { label: "Profile", to: "/profile" },
    ]
    : [
      { label: "Dashboard", to: "/owner/dashboard" },
      { label: "AI Assistant", to: "/ai-chat" },
      { label: "PGs", to: "/pgs", roles: ["SUPER_ADMIN", "OWNER"] },
      { label: "Rooms", to: "/rooms", roles: ["SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN"] },
      { label: "Tenants", to: "/tenants", roles: ["SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN"] },
      { label: "Payments", to: "/payments" },
      { label: "Reports", to: "/reports", roles: ["SUPER_ADMIN", "OWNER"] },
      { label: "Users", to: "/users", roles: ["SUPER_ADMIN"] },
      { label: "Complaints", to: "/complaints", roles: ["SUPER_ADMIN", "OWNER"] },
    ];

  const visibleItems = navItems.filter((item) => !item.roles || (user && item.roles.includes(user.role)));

  const handleLogout = async () => {
    await logout();
    navigate("/");
  };

  return (
    <div className="noir-grain flex min-h-screen bg-noir-black">
      {/* Sidebar — noir keyring: a vertical rule with nav items
          hanging off it like tags on a ring. */}
      <aside className="relative flex w-60 flex-col bg-noir-zinc px-0 py-8 text-white">
        <div className="mb-10 px-6">
          <p className="font-display text-lg font-black tracking-tight text-white">PG Manager</p>
        </div>

        <div className="relative flex-1 pl-8">
          {/* the ring */}
          <div className="absolute left-4 top-1 bottom-1 w-px bg-white/15" aria-hidden="true" />

          <nav className="flex flex-col gap-2">
            {visibleItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `relative ml-1 px-4 py-2 text-sm font-medium transition-all ${isActive
                    ? "-rotate-1 bg-white text-black"
                    : "text-white/70 hover:bg-white/5 hover:text-white"
                  }`
                }
              >
                {({ isActive }) => (
                  <>
                    <span
                      className={`absolute -left-5 top-1/2 h-1.5 w-1.5 -translate-y-1/2 ${isActive ? "bg-noir-red" : "bg-white/25"
                        }`}
                      aria-hidden="true"
                    />
                    {item.label}
                  </>
                )}
              </NavLink>
            ))}
          </nav>
        </div>

        <div className="border-t border-white/10 px-6 pt-4">
          <p className="truncate text-sm font-medium">{user?.fullName}</p>
          <p className="truncate text-xs text-white/50">{user?.role.replace("_", " ")}</p>
          <button
            onClick={handleLogout}
            className="mt-3 text-xs font-medium text-noir-red underline-offset-2 hover:text-white hover:underline"
          >
            Log out
          </button>
        </div>
      </aside>

      <main className="flex-1 overflow-y-auto">
        <div className="mx-auto max-w-6xl px-8 py-8">{children}</div>
      </main>
    </div>
  );
}
