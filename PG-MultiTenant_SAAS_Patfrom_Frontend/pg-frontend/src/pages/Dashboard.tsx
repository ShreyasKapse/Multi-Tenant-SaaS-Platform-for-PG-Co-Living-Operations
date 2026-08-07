import { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import { Card } from "../components/ui/Card";
import { dashboardApi, type DashboardStats } from "../api/dashboard";

function formatCurrency(amount: number) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount);
}

interface StatCardProps {
  label: string;
  value: string | number;
  tab?: "accent" | "teal" | "danger";
}

function StatCard({ label, value, tab = "accent" }: StatCardProps) {
  return (
    <Card tab={tab}>
      <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">{label}</p>
      <p className="mt-2 font-display text-3xl font-black tracking-tight text-white">{value}</p>
    </Card>
  );
}

export default function Dashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    dashboardApi
      .get()
      .then(setStats)
      .catch(() => setError("Couldn't load your dashboard stats. Try refreshing."))
      .finally(() => setIsLoading(false));
  }, []);

  const occupancyRate =
    stats && stats.totalRooms > 0 ? Math.round((stats.occupiedRooms / stats.totalRooms) * 100) : 0;

  return (
    <div>
      <h1 className="text-3xl font-black tracking-tight text-white">
        Welcome back, {user?.fullName?.split(" ")[0]}
      </h1>
      <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
        Here's what's happening across your PGs
      </p>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading your stats…</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {stats && !isLoading && (
        <>
          <div className="mt-8 grid grid-cols-2 gap-4 md:grid-cols-3">
            <StatCard label="PGs" value={stats.totalPgs} />
            <StatCard label="Rooms" value={stats.totalRooms} />
            <StatCard label="Tenants" value={stats.totalTenants} />
            <StatCard label="Occupied Rooms" value={stats.occupiedRooms} tab="teal" />
            <StatCard label="Vacant Rooms" value={stats.vacantRooms} tab={stats.vacantRooms > 0 ? "danger" : "teal"} />
            <StatCard label="Rent Collected" value={formatCurrency(stats.totalRentCollected)} />
          </div>

          <Card className="mt-6">
            <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Occupancy</p>
            <div className="mt-3 h-1.5 w-full overflow-hidden bg-white/10">
              <div
                className="h-full bg-noir-red transition-all"
                style={{ width: `${occupancyRate}%` }}
              />
            </div>
            <p className="mt-2 text-xs text-noir-muted">
              {occupancyRate}% occupied across {stats.totalRooms} room{stats.totalRooms === 1 ? "" : "s"}
            </p>
          </Card>
        </>
      )}
    </div>
  );
}
