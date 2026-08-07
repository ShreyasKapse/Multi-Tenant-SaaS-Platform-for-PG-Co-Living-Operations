import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { useAuth, type UserRole } from "../context/AuthContext";
import { userApi, type AdminUser, type UserUpdateRequest } from "../api/users";

const ROLES: UserRole[] = [
  "SUPER_ADMIN", "OWNER", "PROPERTY_MANAGER", "WARDEN", "SECURITY", "HOUSEKEEPING", "TENANT",
];

const PAGE_SIZE = 10;

export default function Users() {
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState<UserUpdateRequest>({ fullName: "", mobile: "", role: "TENANT" });
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const load = (pageIndex: number) => {
    setIsLoading(true);
    userApi
      .list(pageIndex, PAGE_SIZE)
      .then((data) => {
        setUsers(data.content);
        setTotalPages(data.totalPages);
        setPage(data.number);
      })
      .catch(() => setError("Couldn't load users."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => load(0), []);

  const openEdit = (u: AdminUser) => {
    setEditingId(u.id);
    setForm({ fullName: u.fullName, mobile: u.mobile, role: u.role });
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!editingId) return;
    setFormError(null);
    setIsSaving(true);

    try {
      await userApi.update(editingId, form);
      setModalOpen(false);
      load(page);
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't save this user. Check the fields and try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async (u: AdminUser) => {
    if (!window.confirm(`Delete user "${u.fullName}"? This can't be undone.`)) return;

    try {
      await userApi.remove(u.id);
      load(page);
    } catch (err: any) {
      alert(err?.response?.data?.message || "Couldn't delete this user.");
    }
  };

  return (
    <div>
      <div>
        <h1 className="text-3xl font-black tracking-tight text-white">Users</h1>
        <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
          Everyone with an account on this platform
        </p>
      </div>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading…</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && !error && (
        <div className="mt-6 overflow-hidden border border-white/10">
          <table className="w-full text-left text-sm">
            <thead className="bg-noir-zinc text-noir-muted">
              <tr>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Name</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Email</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Mobile</th>
                <th className="px-4 py-3 font-mono text-xs uppercase tracking-[0.2em]">Role</th>
                <th className="px-4 py-3"></th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id} className="border-t border-white/10 bg-noir-surface">
                  <td className="px-4 py-3 font-medium text-white">{u.fullName}</td>
                  <td className="px-4 py-3 text-noir-muted">{u.email}</td>
                  <td className="px-4 py-3 text-noir-muted">{u.mobile}</td>
                  <td className="px-4 py-3 text-noir-muted">{u.role.replace("_", " ")}</td>
                  <td className="px-4 py-3 text-right">
                    <button
                      className="mr-3 text-sm font-medium text-noir-red hover:underline"
                      onClick={() => openEdit(u)}
                    >
                      Edit
                    </button>
                    <button
                      className="text-sm font-medium text-noir-red hover:underline disabled:cursor-not-allowed disabled:text-noir-muted/40 disabled:no-underline"
                      onClick={() => handleDelete(u)}
                      disabled={currentUser?.id === u.id}
                      title={currentUser?.id === u.id ? "You can't delete your own account" : undefined}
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

      {totalPages > 1 && (
        <div className="mt-4 flex items-center gap-3 text-sm text-noir-muted">
          <Button variant="secondary" disabled={page === 0} onClick={() => load(page - 1)}>
            Previous
          </Button>
          <span>
            Page {page + 1} of {totalPages}
          </span>
          <Button variant="secondary" disabled={page + 1 >= totalPages} onClick={() => load(page + 1)}>
            Next
          </Button>
        </div>
      )}

      {modalOpen && (
        <Modal title="Edit User" onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            <Input
              label="Full name"
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              required
            />
            <Input
              label="Mobile"
              value={form.mobile}
              onChange={(e) => setForm({ ...form, mobile: e.target.value })}
              required
            />
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted">Role</label>
              <select
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
                value={form.role}
                onChange={(e) => setForm({ ...form, role: e.target.value as UserRole })}
              >
                {ROLES.map((role) => (
                  <option key={role} value={role}>
                    {role.replace("_", " ")}
                  </option>
                ))}
              </select>
            </div>

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" isLoading={isSaving}>
                Save changes
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}
