import { useEffect, useState } from "react";
import { Card } from "../components/ui/Card";
import { tenantApi, type TenantDashboardResponse } from "../api/tenants";

function formatCurrency(amount: number) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount);
}

export default function Profile() {
  const [data, setData] = useState<TenantDashboardResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    tenantApi
      .getMe()
      .then(setData)
      .catch(() => setError("Failed to load profile details."))
      .finally(() => setIsLoading(false));
  }, []);

  if (isLoading) {
    return <div className="mt-8 text-sm text-noir-muted">Loading profile...</div>;
  }

  if (error || !data) {
    return (
      <Card tab="danger" className="mt-8">
        <p className="text-sm text-noir-red">{error || "No profile found."}</p>
      </Card>
    );
  }

  return (
    <div>
      <h1 className="text-3xl font-black tracking-tight text-white">My Profile</h1>
      <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
        Your resident registration details
      </p>

      <div className="mt-8 max-w-2xl border border-white/10 bg-noir-surface p-8 relative">
        <div className="absolute top-0 left-8 h-1 w-16 bg-noir-red" />

        <div className="flex flex-col gap-6">
          <div className="flex items-center gap-4 border-b border-white/5 pb-4">
            <div className="h-14 w-14 bg-white/5 border border-white/10 flex items-center justify-center text-xl font-bold text-white font-mono">
              {data.fullName.slice(0, 2).toUpperCase()}
            </div>
            <div>
              <h2 className="text-xl font-bold text-white">{data.fullName}</h2>
              <p className="text-xs font-mono text-noir-muted uppercase tracking-wider">{data.status} Resident</p>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-6 text-sm">
            <div>
              <p className="text-noir-muted">Email Address</p>
              <p className="text-white font-medium mt-0.5">{data.email}</p>
            </div>

            <div>
              <p className="text-noir-muted">Mobile Number</p>
              <p className="text-white font-medium mt-0.5">{data.phone || "N/A"}</p>
            </div>

            <div>
              <p className="text-noir-muted">PG Name</p>
              <p className="text-white font-medium mt-0.5">{data.pgName || "N/A"}</p>
            </div>

            <div>
              <p className="text-noir-muted">Room & Bed</p>
              <p className="text-white font-medium mt-0.5">
                Room {data.roomNumber || "N/A"} — Bed {data.bed || "N/A"}
              </p>
            </div>

            <div>
              <p className="text-noir-muted">Joining Date</p>
              <p className="text-white font-medium mt-0.5">{data.joiningDate || "N/A"}</p>
            </div>

            <div className="sm:col-span-2 border-t border-white/5 pt-4 mt-2">
              <h3 className="text-md font-bold text-white mb-3">Financial Information</h3>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <p className="text-noir-muted">Monthly Rent</p>
                  <p className="text-2xl font-black text-white font-mono mt-0.5">
                    {formatCurrency(data.monthlyRent)}
                  </p>
                </div>
                <div>
                  <p className="text-noir-muted">Security Deposit</p>
                  <p className="text-2xl font-black text-white font-mono mt-0.5">
                    {formatCurrency(data.securityDeposit)}
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
