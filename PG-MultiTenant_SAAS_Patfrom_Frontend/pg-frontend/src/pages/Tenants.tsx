import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { pgApi } from "../api/pg";
import { roomApi, type Room } from "../api/rooms";
import { tenantApi, type Tenant, type TenantRequest } from "../api/tenants";

type FormState = {
  roomId: string;
  fullName: string;
  phone: string;
  email: string;
  aadharNumber: string;
  bed: string;
  monthlyRent: string;
  securityDeposit: string;
  joiningDate: string;
  password: string;
  status: string;
};
const emptyForm: FormState = {
  roomId: "", fullName: "", phone: "", email: "",
  aadharNumber: "", bed: "", monthlyRent: "",
  securityDeposit: "", joiningDate: "", password: "", status: "ACTIVE"
};

const PAGE_SIZE = 10;

export default function Tenants() {
  const [tenants, setTenants] = useState<Tenant[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [searchTerm, setSearchTerm] = useState("");
  const [searchActive, setSearchActive] = useState(false);

  const [roomOptions, setRoomOptions] = useState<(Room & { pgName: string })[]>([]);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const [createdCredentials, setCreatedCredentials] = useState<{ email: string; password: string } | null>(null);

  // Flatten every room across every PG the owner has, for the create/edit dropdown.
  useEffect(() => {
    pgApi
      .list()
      .then(async (pgs) => {
        const roomLists = await Promise.all(pgs.map((pg) => roomApi.listByPg(pg.id)));
        const flattened = pgs.flatMap((pg, i) => roomLists[i].map((room) => ({ ...room, pgName: pg.name })));
        setRoomOptions(flattened);
      })
      .catch(() => {
        // Non-fatal for viewing the list — only blocks add/edit.
      });
  }, []);

  const loadPage = (pageIndex: number) => {
    setIsLoading(true);
    setSearchActive(false);
    tenantApi
      .listAll(pageIndex, PAGE_SIZE)
      .then((data) => {
        setTenants(data.content);
        setTotalPages(data.totalPages);
        setPage(data.number);
      })
      .catch(() => setError("Couldn't load tenants."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => loadPage(0), []);

  const performSearch = (term: string) => {
    setIsLoading(true);
    setSearchActive(true);
    tenantApi
      .search(term)
      .then(setTenants)
      .catch(() => setError("Search failed."))
      .finally(() => setIsLoading(false));
  };

  const runSearch = (e: FormEvent) => {
    e.preventDefault();
    if (!searchTerm.trim()) {
      loadPage(0);
      return;
    }
    performSearch(searchTerm.trim());
  };

  const refresh = () => (searchActive ? performSearch(searchTerm.trim()) : loadPage(page));

  const openCreate = () => {
    setEditingId(null);
    setForm(emptyForm);
    setFormError(null);
    setModalOpen(true);
  };

  const openEdit = (tenant: Tenant) => {
    setEditingId(tenant.id);
    setForm({
      roomId: String(tenant.room?.id ?? ""),
      fullName: tenant.fullName,
      phone: tenant.phone,
      email: tenant.email,
      aadharNumber: tenant.aadharNumber ?? "",
      bed: tenant.bed ?? "",
      monthlyRent: tenant.monthlyRent != null ? String(tenant.monthlyRent) : "",
      securityDeposit: tenant.securityDeposit != null ? String(tenant.securityDeposit) : "",
      joiningDate: tenant.joiningDate ?? "",
      password: "",
      status: tenant.status ?? "ACTIVE",
    });
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setIsSaving(true);
    setCreatedCredentials(null);

    const payload: TenantRequest = {
      roomId: Number(form.roomId),
      fullName: form.fullName,
      phone: form.phone,
      email: form.email,
      aadharNumber: form.aadharNumber || undefined,
      bed: form.bed,
      monthlyRent: Number(form.monthlyRent),
      securityDeposit: Number(form.securityDeposit),
      joiningDate: form.joiningDate,
      password: form.password || undefined,
      status: form.status || "ACTIVE",
    };

    try {
      if (editingId) {
        await tenantApi.update(editingId, payload);
        setModalOpen(false);
        refresh();
      } else {
        // create returns a message string that contains the credentials
        const message = await tenantApi.create(payload) as any;
        const msg: string = message?.message ?? String(message);
        const pwMatch = msg.match(/Password:\s*(\S+)/);
        const pw = pwMatch ? pwMatch[1] : (form.password || "Temp@123");
        setCreatedCredentials({ email: form.email, password: pw });
        setModalOpen(false);
        refresh();
      }
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't save this tenant. Check the fields and try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async (tenant: Tenant) => {
    if (!window.confirm(`Remove tenant "${tenant.fullName}"? This can't be undone.`)) return;

    try {
      await tenantApi.remove(tenant.id);
      refresh();
    } catch (err: any) {
      alert(err?.response?.data?.message || "Couldn't remove this tenant.");
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">Tenants</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            Everyone currently housed across your PGs
          </p>
        </div>
        <Button onClick={openCreate} disabled={roomOptions.length === 0}>
          + Add Tenant
        </Button>
      </div>

      {/* Credential confirmation banner after adding a new tenant */}
      {createdCredentials && (
        <Card tab="teal" className="mt-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <p className="font-semibold text-white mb-1">✓ Tenant added. Share these login credentials:</p>
              <p className="font-mono text-sm text-white">Email: <span className="text-noir-foreground">{createdCredentials.email}</span></p>
              <p className="font-mono text-sm text-white">Password: <span className="text-noir-foreground">{createdCredentials.password}</span></p>
              <p className="mt-2 text-xs text-noir-muted">The tenant can now log in with these credentials and change their password.</p>
            </div>
            <button onClick={() => setCreatedCredentials(null)} className="text-noir-muted hover:text-white text-sm">✕</button>
          </div>
        </Card>
      )}

      <form onSubmit={runSearch} className="mt-6 flex max-w-sm gap-2">
        <Input
          label="Search by name"
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          placeholder="e.g. Priya"
        />
        <Button type="submit" variant="secondary" className="mt-6 h-fit">
          Search
        </Button>
      </form>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading…</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && !error && tenants.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">
            {searchActive ? "No tenants match that search." : "No tenants yet."}
          </p>
        </Card>
      )}

      {!isLoading && tenants.length > 0 && (
        <div className="mt-6 overflow-hidden border border-white/10">
          <table className="w-full text-left text-sm">
            <thead className="bg-noir-zinc text-noir-muted">
              <tr>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Name</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Phone</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Room</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">PG</th>
                <th className="px-4 py-3"></th>
              </tr>
            </thead>
            <tbody>
              {tenants.map((tenant) => (
                <tr key={tenant.id} className="border-t border-white/10 bg-noir-surface">
                  <td className="px-4 py-3 font-medium text-white">{tenant.fullName}</td>
                  <td className="px-4 py-3 text-noir-muted">{tenant.phone}</td>
                  <td className="px-4 py-3 text-noir-muted">{tenant.room?.roomNumber}</td>
                  <td className="px-4 py-3 text-noir-muted">{tenant.room?.pg?.name}</td>
                  <td className="px-4 py-3 text-right">
                    <button
                      className="mr-3 text-sm font-medium text-noir-red hover:underline"
                      onClick={() => openEdit(tenant)}
                    >
                      Edit
                    </button>
                    <button
                      className="text-sm font-medium text-noir-red hover:underline"
                      onClick={() => handleDelete(tenant)}
                    >
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {!searchActive && totalPages > 1 && (
        <div className="mt-4 flex items-center gap-3 text-sm text-noir-muted">
          <Button variant="secondary" disabled={page === 0} onClick={() => loadPage(page - 1)}>
            Previous
          </Button>
          <span>
            Page {page + 1} of {totalPages}
          </span>
          <Button variant="secondary" disabled={page + 1 >= totalPages} onClick={() => loadPage(page + 1)}>
            Next
          </Button>
        </div>
      )}

      {modalOpen && (
        <Modal title={editingId ? "Edit Tenant" : "Add Tenant"} onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            {/* --- Room --- */}
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted">Room</label>
              <select
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
                value={form.roomId}
                onChange={(e) => setForm({ ...form, roomId: e.target.value })}
                required
              >
                <option value="" disabled>Select a room</option>
                {roomOptions.map((room) => (
                  <option key={room.id} value={room.id}>
                    {room.pgName} — Room {room.roomNumber} ({room.occupied}/{room.capacity})
                  </option>
                ))}
              </select>
            </div>

            {/* --- Basic Info --- */}
            <Input label="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
            <Input label="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="10-digit mobile" required />
            <Input label="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
            <Input label="Aadhaar number (optional)" value={form.aadharNumber} onChange={(e) => setForm({ ...form, aadharNumber: e.target.value })} />

            {/* --- Room/Bed --- */}
            <Input label="Bed" value={form.bed} onChange={(e) => setForm({ ...form, bed: e.target.value })} placeholder="e.g. B1" required />

            {/* --- Financial --- */}
            <div className="grid grid-cols-2 gap-4">
              <Input
                label="Monthly Rent (₹)"
                type="number"
                min={0}
                value={form.monthlyRent}
                onChange={(e) => setForm({ ...form, monthlyRent: e.target.value })}
                required
              />
              <Input
                label="Security Deposit (₹)"
                type="number"
                min={0}
                value={form.securityDeposit}
                onChange={(e) => setForm({ ...form, securityDeposit: e.target.value })}
                required
              />
            </div>

            {/* --- Joining Date --- */}
            <Input
              label="Joining Date"
              type="date"
              value={form.joiningDate}
              onChange={(e) => setForm({ ...form, joiningDate: e.target.value })}
              required
            />

            {/* --- Account Password (only on create) --- */}
            {!editingId && (
              <Input
                label="Login Password (leave blank for Temp@123)"
                type="password"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="Temp@123"
              />
            )}

            {/* --- Status (edit only) --- */}
            {editingId && (
              <div className="flex flex-col gap-1.5">
                <label className="text-sm font-medium text-noir-muted">Status</label>
                <select
                  className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none"
                  value={form.status}
                  onChange={(e) => setForm({ ...form, status: e.target.value })}
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="INACTIVE">INACTIVE</option>
                </select>
              </div>
            )}

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>Cancel</Button>
              <Button type="submit" isLoading={isSaving}>
                {editingId ? "Save changes" : "Add Tenant"}
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}
