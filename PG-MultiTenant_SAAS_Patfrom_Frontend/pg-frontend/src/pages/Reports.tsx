import { useEffect, useState } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { dashboardApi, type DashboardStats } from "../api/dashboard";
import { paymentApi, type Payment } from "../api/payments";
import { complaintApi, type Complaint } from "../api/complaints";

function formatCurrency(amount: number) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount);
}

export default function Reports() {
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [pendingPayments, setPendingPayments] = useState<Payment[]>([]);
  const [complaints, setComplaints] = useState<Complaint[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [bulkGenMonth, setBulkGenMonth] = useState("");
  const [bulkGenYear, setBulkGenYear] = useState(new Date().getFullYear());
  const [isGenerating, setIsGenerating] = useState(false);
  const [genMessage, setGenMessage] = useState<string | null>(null);

  const MONTHS = [
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
  ];

  const loadData = () => {
    setIsLoading(true);
    Promise.all([
      dashboardApi.get(),
      paymentApi.listPending(),
      complaintApi.listForOwner().catch(() => [] as Complaint[])
    ])
      .then(([statsData, pendingData, complaintsData]) => {
        setStats(statsData);
        setPendingPayments(pendingData);
        setComplaints(complaintsData);
      })
      .catch(() => setError("Failed to load reports summary."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => {
    loadData();
    // Default bulk gen month to current month name
    const currentMonthName = new Date().toLocaleString('default', { month: 'long' });
    setBulkGenMonth(currentMonthName);
  }, []);

  const handleBulkGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!bulkGenMonth) return;
    setIsGenerating(true);
    setGenMessage(null);

    try {
      const response = await paymentApi.generateRent(bulkGenMonth, Number(bulkGenYear));
      setGenMessage(response.message || "Rent generated successfully!");
      loadData(); // reload stats and pending list
    } catch (err: any) {
      setGenMessage(err?.response?.data?.message || "Failed to generate rent.");
    } finally {
      setIsGenerating(false);
    }
  };

  if (isLoading) {
    return <div className="mt-8 text-sm text-noir-muted">Loading reports...</div>;
  }

  if (error) {
    return (
      <Card tab="danger" className="mt-8">
        <p className="text-sm text-noir-red">{error}</p>
      </Card>
    );
  }

  const totalPendingAmount = pendingPayments.reduce((acc, curr) => acc + curr.amount, 0);
  const pendingComplaints = complaints.filter(c => c.status === "PENDING").length;

  return (
    <div>
      <h1 className="text-3xl font-black tracking-tight text-white">Reports & Utility</h1>
      <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
        Financial summary, bulk actions, and occupancy statistics
      </p>

      {/* Main KPI cards */}
      <div className="mt-8 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Card>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Rent Collected</p>
          <p className="mt-2 text-2xl font-black text-white font-mono">
            {stats ? formatCurrency(stats.totalRentCollected) : "₹0"}
          </p>
        </Card>

        <Card tab="danger">
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Outstanding Rent</p>
          <p className="mt-2 text-2xl font-black text-white font-mono">
            {formatCurrency(totalPendingAmount)}
          </p>
          <p className="text-xs text-noir-muted mt-1">{pendingPayments.length} pending receipts</p>
        </Card>

        <Card tab={pendingComplaints > 0 ? "accent" : "teal"}>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Pending Issues</p>
          <p className="mt-2 text-2xl font-bold text-white">
            {pendingComplaints} Active
          </p>
          <p className="text-xs text-noir-muted mt-1">Complaints to resolve</p>
        </Card>

        <Card>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Occupancy</p>
          <p className="mt-2 text-2xl font-bold text-white">
            {stats && stats.totalRooms > 0 
              ? `${Math.round((stats.occupiedRooms / stats.totalRooms) * 100)}%` 
              : "0%"}
          </p>
          <p className="text-xs text-noir-muted mt-1">
            {stats ? `${stats.occupiedRooms}/${stats.totalRooms} rooms occupied` : ""}
          </p>
        </Card>
      </div>

      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Bulk Actions (Generate Rent) */}
        <div className="border border-white/10 bg-noir-surface p-6 h-fit">
          <h2 className="text-xl font-bold text-white mb-4">Bulk Rent Generator</h2>
          <p className="text-sm text-noir-muted mb-4 leading-relaxed">
            Create pending payment records for all active tenants. Existing payments for the selected month/year will be automatically skipped.
          </p>
          <form onSubmit={handleBulkGenerate} className="flex flex-col gap-4">
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted font-mono uppercase tracking-wider text-xs">Month</label>
              <select
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none"
                value={bulkGenMonth}
                onChange={(e) => setBulkGenMonth(e.target.value)}
                required
              >
                {MONTHS.map(m => (
                  <option key={m} value={m}>{m}</option>
                ))}
              </select>
            </div>

            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted font-mono uppercase tracking-wider text-xs">Year</label>
              <input
                type="number"
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none"
                value={bulkGenYear}
                onChange={(e) => setBulkGenYear(Number(e.target.value))}
                min={2020}
                max={2100}
                required
              />
            </div>

            {genMessage && (
              <p className="text-xs font-mono border border-white/10 p-2 bg-noir-black text-white whitespace-pre-line">
                {genMessage}
              </p>
            )}

            <Button type="submit" isLoading={isGenerating}>
              Generate Rent Bills
            </Button>
          </form>
        </div>

        {/* Pending Payments Table */}
        <div className="border border-white/10 bg-noir-surface p-6 lg:col-span-2">
          <h2 className="text-xl font-bold text-white mb-4">Outstanding Payments Ledger</h2>
          
          {pendingPayments.length === 0 ? (
            <p className="text-sm text-noir-muted">No pending payments found.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm border-collapse">
                <thead>
                  <tr className="border-b border-white/10 text-noir-muted">
                    <th className="py-2 font-mono text-xs uppercase tracking-wider">Tenant</th>
                    <th className="py-2 font-mono text-xs uppercase tracking-wider">Room</th>
                    <th className="py-2 font-mono text-xs uppercase tracking-wider">Period</th>
                    <th className="py-2 font-mono text-xs uppercase tracking-wider text-right">Amount</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingPayments.map((p) => (
                    <tr key={p.id} className="border-b border-white/5 hover:bg-white/5 transition-colors">
                      <td className="py-3 font-medium text-white">{p.tenant?.fullName}</td>
                      <td className="py-3 text-noir-muted">{p.tenant?.room?.roomNumber}</td>
                      <td className="py-3 text-noir-muted font-mono text-xs">{p.month} {p.year}</td>
                      <td className="py-3 text-white text-right font-mono font-semibold">{formatCurrency(p.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
