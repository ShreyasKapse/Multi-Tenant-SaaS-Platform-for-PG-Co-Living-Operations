import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { tenantApi, type TenantDashboardResponse } from "../api/tenants";
import { paymentApi, type Payment } from "../api/payments";
import { razorpayApi } from "../api/razorpay";
import { loadRazorpayScript } from "../utils/razorpay";

function formatCurrency(amount: number) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount);
}

export default function TenantDashboard() {
  const [data, setData] = useState<TenantDashboardResponse | null>(null);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isPaying, setIsPaying] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([
      tenantApi.getMe(),
      paymentApi.listMyPayments().catch(() => [] as Payment[])
    ])
      .then(([dashboardData, paymentHistory]) => {
        setData(dashboardData);
        setPayments(paymentHistory);
      })
      .catch((err) => {
        setError(err?.response?.data?.message || "Failed to load dashboard data. Please try again.");
      })
      .finally(() => setIsLoading(false));
  }, []);

  const handlePayRent = async () => {
    if (!data) return;
    setIsPaying(true);
    setError(null);

    const pendingPayment = payments.find(p => p.status === "PENDING");
    const amount = pendingPayment ? pendingPayment.amount : data.monthlyRent;
    const currentMonth = pendingPayment ? pendingPayment.month : new Date().toLocaleString('default', { month: 'long' });
    const currentYear = pendingPayment ? pendingPayment.year : new Date().getFullYear();

    try {
      const order = await razorpayApi.createOrder({
        tenantId: data.tenantId,
        month: currentMonth,
        year: currentYear,
        amount: amount,
      });

      await loadRazorpayScript();

      const razorpay = new (window as any).Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountInPaise,
        currency: order.currency,
        name: "PG Manager",
        description: `Rent — ${currentMonth} ${currentYear}`,
        order_id: order.razorpayOrderId,
        prefill: {
          name: data.fullName,
          email: data.email,
          contact: data.phone,
        },
        theme: { color: "#ef4444" },
        handler: async (response: any) => {
          try {
            await razorpayApi.verify({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            // Refresh dashboard
            const updatedDashboard = await tenantApi.getMe();
            const updatedPayments = await paymentApi.listMyPayments();
            setData(updatedDashboard);
            setPayments(updatedPayments);
            alert("Payment successful and verified!");
          } catch {
            alert("Payment verification failed. Please contact support.");
          }
        },
        modal: {
          ondismiss: () => {
            setIsPaying(false);
          }
        }
      });

      razorpay.open();
    } catch (err: any) {
      setError(err?.response?.data?.message || "Couldn't initiate online payment. Try again.");
      setIsPaying(false);
    }
  };

  if (isLoading) {
    return <div className="mt-8 text-sm text-noir-muted">Loading your tenant dashboard...</div>;
  }

  if (error && !data) {
    return (
      <Card tab="danger" className="mt-8">
        <p className="text-sm text-noir-red">{error}</p>
      </Card>
    );
  }

  if (!data) {
    return (
      <Card tab="danger" className="mt-8">
        <p className="text-sm text-noir-red">No tenant profile found for your account.</p>
      </Card>
    );
  }

  // Get latest PENDING payment or calculate payment status
  const pendingPayment = payments.find(p => p.status === "PENDING");
  const isPaid = !pendingPayment && data.paymentStatus === "PAID";

  return (
    <div>
      <h1 className="text-3xl font-black tracking-tight text-white">
        Welcome, {data.fullName.split(" ")[0]}
      </h1>
      <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
        Your Personal PG Resident Portal
      </p>

      {error && (
        <Card tab="danger" className="mt-6">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      <div className="mt-8 grid grid-cols-1 gap-6 md:grid-cols-3">
        {/* PG Info */}
        <Card>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">My PG</p>
          <p className="mt-2 text-2xl font-bold text-white">{data.pgName || "Not Assigned"}</p>
          <p className="mt-1 text-sm text-noir-muted">{data.pgAddress || "Address not available"}</p>
        </Card>

        {/* Room Info */}
        <Card>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Room & Bed</p>
          <p className="mt-2 text-2xl font-bold text-white">Room {data.roomNumber || "N/A"}</p>
          <p className="mt-1 text-sm text-noir-muted">Bed: {data.bed || "Not Assigned"}</p>
        </Card>

        {/* Rent & Due Info */}
        <Card tab={pendingPayment ? "danger" : "teal"}>
          <p className="font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">Payment Status</p>
          <p className="mt-2 text-2xl font-bold text-white">
            {pendingPayment ? "Rent Due" : isPaid ? "Paid" : "No Due Rent"}
          </p>
          <p className="mt-1 text-sm text-noir-muted">
            {pendingPayment ? `Amount: ${formatCurrency(pendingPayment.amount)}` : `Monthly: ${formatCurrency(data.monthlyRent)}`}
          </p>
        </Card>
      </div>

      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Left Column: Rent Details and Owner Info */}
        <div className="flex flex-col gap-6 lg:col-span-2">
          <div className="border border-white/10 bg-noir-surface p-6">
            <h2 className="text-xl font-bold text-white">Rental Agreement details</h2>
            <div className="mt-4 grid grid-cols-2 gap-4 text-sm">
              <div>
                <p className="text-noir-muted">Monthly Rent</p>
                <p className="text-white font-semibold">{formatCurrency(data.monthlyRent)}</p>
              </div>
              <div>
                <p className="text-noir-muted">Security Deposit</p>
                <p className="text-white font-semibold">{formatCurrency(data.securityDeposit)}</p>
              </div>
              <div>
                <p className="text-noir-muted">Joining Date</p>
                <p className="text-white font-semibold">{data.joiningDate || "N/A"}</p>
              </div>
              <div>
                <p className="text-noir-muted">Status</p>
                <p className="text-white font-semibold">{data.status}</p>
              </div>
              <div>
                <p className="text-noir-muted">Rent Due Date</p>
                <p className="text-white font-semibold">5th of every month</p>
              </div>
            </div>
          </div>

          <div className="border border-white/10 bg-noir-surface p-6">
            <h2 className="text-xl font-bold text-white">Landlord / Owner Contact</h2>
            <div className="mt-4 flex flex-col gap-2 text-sm">
              <div className="flex justify-between">
                <span className="text-noir-muted">Owner Name:</span>
                <span className="text-white font-semibold">{data.ownerName || "N/A"}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-noir-muted">Owner Contact:</span>
                <span className="text-white font-semibold">{data.ownerContact || "N/A"}</span>
              </div>
            </div>
          </div>
        </div>

        {/* Right Column: Actions */}
        <div className="flex flex-col gap-6">
          <div className="border border-white/10 bg-noir-surface p-6 flex flex-col gap-4">
            <h2 className="text-xl font-bold text-white">Quick Actions</h2>

            {pendingPayment && (
              <Button onClick={handlePayRent} isLoading={isPaying} className="w-full">
                Pay Due Rent Now ({formatCurrency(pendingPayment.amount)})
              </Button>
            )}

            {!pendingPayment && (
              <Button onClick={handlePayRent} isLoading={isPaying} variant="secondary" className="w-full">
                Prepay Rent ({formatCurrency(data.monthlyRent)})
              </Button>
            )}

            <Button onClick={() => navigate("/complaints")} variant="secondary" className="w-full">
              Raise a Complaint
            </Button>
            <Link to="/payments">
              <Button variant="ghost" className="w-full border border-white/15">
                View Payment History
              </Button>
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
