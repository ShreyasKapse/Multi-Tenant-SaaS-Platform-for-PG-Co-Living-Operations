import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { useAuth } from "../context/AuthContext";
import { tenantApi, type Tenant } from "../api/tenants";
import { paymentApi, type Payment, type PaymentRequest } from "../api/payments";
import { razorpayApi } from "../api/razorpay";
import { loadRazorpayScript } from "../utils/razorpay";

type FormState = { month: string; year: string; amount: string };
type Method = "CASH" | "ONLINE";
const emptyForm: FormState = { month: "", year: String(new Date().getFullYear()), amount: "" };

const MONTHS = [
  "January", "February", "March", "April", "May", "June",
  "July", "August", "September", "October", "November", "December",
];

function statusTab(status: string): "accent" | "teal" | "danger" {
  if (status === "PAID") return "teal";
  if (status === "FAILED") return "danger";
  return "accent"; // PENDING
}

// ─────────────────────────────────────────────────────────────────────────────
// TENANT view — sees only own payments, can pay PENDING ones via Razorpay
// ─────────────────────────────────────────────────────────────────────────────
function TenantPayments() {
  const [payments, setPayments] = useState<Payment[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isPaying, setIsPaying] = useState<number | null>(null);

  const loadPayments = () => {
    setIsLoading(true);
    paymentApi.listMyPayments()
      .then(setPayments)
      .catch(() => setError("Failed to load your payment history."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => { loadPayments(); }, []);

  const handlePayOnline = async (payment: Payment) => {
    setIsPaying(payment.id);
    setError(null);

    try {
      const tenantData = await tenantApi.getMe();
      const order = await razorpayApi.createOrder({
        tenantId: tenantData.tenantId,
        month: payment.month,
        year: payment.year,
        amount: payment.amount,
      });

      await loadRazorpayScript();

      const razorpay = new (window as any).Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountInPaise,
        currency: order.currency,
        name: "PG Manager",
        description: `Rent — ${payment.month} ${payment.year}`,
        order_id: order.razorpayOrderId,
        prefill: {
          name: tenantData.fullName,
          email: tenantData.email,
          contact: tenantData.phone,
        },
        theme: { color: "#ef4444" },
        handler: async (response: any) => {
          try {
            await razorpayApi.verify({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            loadPayments();
          } catch {
            setError("Payment signature check failed. Contact your PG owner.");
          } finally {
            setIsPaying(null);
          }
        },
        modal: {
          ondismiss: () => setIsPaying(null),
        },
      });

      razorpay.open();
    } catch (err: any) {
      setError(err?.response?.data?.message || "Couldn't start payment. Try again.");
      setIsPaying(null);
    }
  };

  return (
    <div>
      <h1 className="text-3xl font-black tracking-tight text-white">Payment History</h1>
      <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
        Your rent payment records
      </p>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading...</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && payments.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No payment records yet.</p>
        </Card>
      )}

      <div className="mt-6 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {payments.map((payment) => (
          <Card key={payment.id} tab={statusTab(payment.status)}>
            <div className="flex items-start justify-between">
              <p className="font-display text-xl font-bold tracking-tight text-white">
                {payment.month} {payment.year}
              </p>
              <span className={`border px-2.5 py-1 font-mono text-xs uppercase tracking-[0.15em] ${
                payment.status === "PAID"
                  ? "border-white/25 text-white/70"
                  : "border-noir-red text-noir-red"
              }`}>
                {payment.status}
              </span>
            </div>
            <p className="mt-2 font-display text-2xl font-black text-white">
              ₹{payment.amount.toLocaleString("en-IN")}
            </p>
            {payment.paymentMethod && (
              <p className="font-mono text-xs uppercase tracking-[0.2em] text-noir-muted">
                via {payment.paymentMethod}
              </p>
            )}
            {payment.paymentDate && (
              <p className="text-xs text-noir-muted mt-1">
                Paid on {new Date(payment.paymentDate).toLocaleDateString("en-IN")}
              </p>
            )}
            {payment.status === "PENDING" && (
              <Button
                className="mt-4 w-full"
                onClick={() => handlePayOnline(payment)}
                isLoading={isPaying === payment.id}
              >
                Pay Now
              </Button>
            )}
          </Card>
        ))}
      </div>
    </div>
  );
}

// ─────────────────────────────────────────────────────────────────────────────
// OWNER view — select tenant, view & manage all their payments
// ─────────────────────────────────────────────────────────────────────────────
function OwnerPayments() {
  const [tenants, setTenants] = useState<Tenant[]>([]);
  const [selectedTenantId, setSelectedTenantId] = useState<number | null>(null);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [method, setMethod] = useState<Method>("CASH");
  const [form, setForm] = useState<FormState>(emptyForm);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    tenantApi
      .listAll(0, 100, "fullName")
      .then((data) => {
        setTenants(data.content);
        if (data.content.length > 0) setSelectedTenantId(data.content[0].id);
        else setIsLoading(false);
      })
      .catch(() => {
        setError("Couldn't load your tenants.");
        setIsLoading(false);
      });
  }, []);

  const loadPayments = (tenantId: number) => {
    setIsLoading(true);
    paymentApi
      .listByTenant(tenantId)
      .then(setPayments)
      .catch(() => setError("Couldn't load payments for this tenant."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => {
    if (selectedTenantId !== null) loadPayments(selectedTenantId);
    setSuccessMessage(null);
  }, [selectedTenantId]);

  const openCreate = () => {
    setEditingId(null);
    setMethod("CASH");
    setForm(emptyForm);
    setFormError(null);
    setSuccessMessage(null);
    setModalOpen(true);
  };

  const openEdit = (payment: Payment) => {
    setEditingId(payment.id);
    setMethod("CASH");
    setForm({ month: payment.month, year: String(payment.year), amount: String(payment.amount) });
    setFormError(null);
    setModalOpen(true);
  };

  const handlePayOnline = async () => {
    if (!selectedTenantId) return;
    setFormError(null);
    setIsSaving(true);

    try {
      const order = await razorpayApi.createOrder({
        tenantId: selectedTenantId,
        month: form.month,
        year: Number(form.year),
        amount: Number(form.amount),
      });

      await loadRazorpayScript();

      const tenant = tenants.find((t) => t.id === selectedTenantId);
      const razorpay = new (window as any).Razorpay({
        key: order.razorpayKeyId,
        amount: order.amountInPaise,
        currency: order.currency,
        name: "PG Manager",
        description: `Rent — ${form.month} ${form.year}`,
        order_id: order.razorpayOrderId,
        prefill: { name: tenant?.fullName, email: tenant?.email, contact: tenant?.phone },
        theme: { color: "#ef4444" },
        handler: async (response: any) => {
          try {
            await razorpayApi.verify({
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            setModalOpen(false);
            setSuccessMessage("Payment verified successfully.");
          } catch {
            setError("Razorpay confirmed the payment but signature check failed.");
          } finally {
            loadPayments(selectedTenantId);
          }
        },
        modal: { ondismiss: () => setIsSaving(false) },
      });

      razorpay.open();
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't start the payment. Try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedTenantId) return;

    if (!editingId && method === "ONLINE") {
      await handlePayOnline();
      return;
    }

    setFormError(null);
    setIsSaving(true);

    const payload: PaymentRequest = {
      tenantId: selectedTenantId,
      month: form.month,
      year: Number(form.year),
      amount: Number(form.amount),
    };

    try {
      if (editingId) {
        await paymentApi.update(editingId, payload);
      } else {
        await paymentApi.create(payload);
      }
      setModalOpen(false);
      loadPayments(selectedTenantId);
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't save this payment.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async (payment: Payment) => {
    if (!window.confirm(`Delete the ${payment.month} ${payment.year} payment record? This can't be undone.`)) return;
    if (!selectedTenantId) return;

    try {
      await paymentApi.remove(payment.id);
      loadPayments(selectedTenantId);
    } catch (err: any) {
      alert(err?.response?.data?.message || "Couldn't delete this payment.");
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">Payments</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            Rent payment history, tenant by tenant
          </p>
        </div>
        {selectedTenantId && <Button onClick={openCreate}>+ Record Payment</Button>}
      </div>

      {successMessage && (
        <Card tab="teal" className="mt-6">
          <p className="text-sm text-white">{successMessage}</p>
        </Card>
      )}

      {tenants.length === 0 && !isLoading && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No tenants yet — add a tenant first to record payments.</p>
        </Card>
      )}

      {tenants.length > 0 && (
        <div className="mt-6 max-w-xs">
          <label className="text-sm font-medium text-noir-muted">Tenant</label>
          <select
            className="mt-1.5 w-full border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
            value={selectedTenantId ?? ""}
            onChange={(e) => setSelectedTenantId(Number(e.target.value))}
          >
            {tenants.map((tenant) => (
              <option key={tenant.id} value={tenant.id}>
                {tenant.fullName} — Room {tenant.room?.roomNumber}
              </option>
            ))}
          </select>
        </div>
      )}

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading…</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && !error && selectedTenantId && payments.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No payments recorded for this tenant yet.</p>
        </Card>
      )}

      <div className="mt-6 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {payments.map((payment) => (
          <Card key={payment.id} tab={statusTab(payment.status)}>
            <div className="flex items-start justify-between">
              <p className="font-display text-xl font-bold tracking-tight text-white">
                {payment.month} {payment.year}
              </p>
              <span className={`border px-2.5 py-1 font-mono text-xs uppercase tracking-[0.15em] ${
                payment.status === "PAID"
                  ? "border-white/25 text-white/70"
                  : payment.status === "FAILED"
                  ? "border-noir-red text-noir-red"
                  : "border-noir-red text-noir-red"
              }`}>
                {payment.status}
              </span>
            </div>
            <p className="mt-2 font-display text-2xl font-black text-white">
              ₹{payment.amount.toLocaleString("en-IN")}
            </p>
            {payment.paymentMethod && (
              <p className="font-mono text-xs uppercase tracking-[0.2em] text-noir-muted">
                via {payment.paymentMethod}
              </p>
            )}
            <div className="mt-4 flex gap-2">
              <Button variant="secondary" onClick={() => openEdit(payment)}>Edit</Button>
              <Button variant="danger" onClick={() => handleDelete(payment)}>Delete</Button>
            </div>
          </Card>
        ))}
      </div>

      {modalOpen && (
        <Modal title={editingId ? "Edit Payment" : "Record Payment"} onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            {!editingId && (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-noir-muted">How was this paid?</label>
                <div className="flex gap-4 text-sm text-white">
                  <label className="flex items-center gap-2">
                    <input type="radio" name="method" checked={method === "CASH"} onChange={() => setMethod("CASH")} />
                    Cash / already received
                  </label>
                  <label className="flex items-center gap-2">
                    <input type="radio" name="method" checked={method === "ONLINE"} onChange={() => setMethod("ONLINE")} />
                    Collect online (Razorpay)
                  </label>
                </div>
              </div>
            )}

            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted">Month</label>
              <select
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none"
                value={form.month}
                onChange={(e) => setForm({ ...form, month: e.target.value })}
                required
              >
                <option value="" disabled>Select a month</option>
                {MONTHS.map((m) => <option key={m} value={m}>{m}</option>)}
              </select>
            </div>
            <Input label="Year" type="number" min={2024} value={form.year} onChange={(e) => setForm({ ...form, year: e.target.value })} required />
            <Input label="Amount (₹)" type="number" min={1} value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} required />

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>Cancel</Button>
              <Button type="submit" isLoading={isSaving}>
                {editingId ? "Save changes" : method === "ONLINE" ? "Pay with Razorpay" : "Record Payment"}
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

// ─────────────────────────────────────────────────────────────────────────────
// Root export — picks the right view based on the logged-in role
// ─────────────────────────────────────────────────────────────────────────────
export default function Payments() {
  const { user } = useAuth();
  return user?.role === "TENANT" ? <TenantPayments /> : <OwnerPayments />;
}
