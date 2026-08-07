import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { pgApi, type Pg, type PgRequest } from "../api/pg";

const emptyForm: PgRequest = { name: "", address: "", city: "", state: "", pincode: "" };

export default function Pgs() {
  const [pgs, setPgs] = useState<Pg[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState<PgRequest>(emptyForm);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const load = () => {
    setIsLoading(true);
    pgApi
      .list()
      .then(setPgs)
      .catch(() => setError("Couldn't load your PGs. Try refreshing."))
      .finally(() => setIsLoading(false));
  };

  useEffect(load, []);

  const openCreate = () => {
    setEditingId(null);
    setForm(emptyForm);
    setFormError(null);
    setModalOpen(true);
  };

  const openEdit = (pg: Pg) => {
    setEditingId(pg.id);
    setForm({ name: pg.name, address: pg.address, city: pg.city, state: pg.state, pincode: pg.pincode });
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setIsSaving(true);

    try {
      if (editingId) {
        await pgApi.update(editingId, form);
      } else {
        await pgApi.create(form);
      }
      setModalOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't save this PG. Check the fields and try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async (pg: Pg) => {
    if (!window.confirm(`Delete "${pg.name}"? This can't be undone.`)) return;

    try {
      await pgApi.remove(pg.id);
      load();
    } catch (err: any) {
      alert(err?.response?.data?.message || "Couldn't delete this PG.");
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">Your PGs</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            Properties you manage on this platform
          </p>
        </div>
        <Button onClick={openCreate}>+ Add PG</Button>
      </div>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading…</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && !error && pgs.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No PGs yet — add your first property to get started.</p>
        </Card>
      )}

      <div className="mt-8 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {pgs.map((pg) => (
          <Card key={pg.id}>
            <p className="font-display text-xl font-bold tracking-tight text-white">{pg.name}</p>
            <p className="mt-1 text-sm text-noir-muted">{pg.address}</p>
            <p className="text-sm text-noir-muted">
              {pg.city}, {pg.state} – {pg.pincode}
            </p>
            <div className="mt-4 flex gap-2">
              <Button variant="secondary" onClick={() => openEdit(pg)}>
                Edit
              </Button>
              <Button variant="danger" onClick={() => handleDelete(pg)}>
                Delete
              </Button>
            </div>
          </Card>
        ))}
      </div>

      {modalOpen && (
        <Modal title={editingId ? "Edit PG" : "Add PG"} onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            <Input
              label="PG name"
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              required
            />
            <Input
              label="Address"
              value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })}
              required
            />
            <div className="grid grid-cols-2 gap-4">
              <Input
                label="City"
                value={form.city}
                onChange={(e) => setForm({ ...form, city: e.target.value })}
                required
              />
              <Input
                label="State"
                value={form.state}
                onChange={(e) => setForm({ ...form, state: e.target.value })}
                required
              />
            </div>
            <Input
              label="Pincode"
              value={form.pincode}
              onChange={(e) => setForm({ ...form, pincode: e.target.value })}
              maxLength={6}
              pattern="\d{6}"
              title="6-digit pincode"
              required
            />

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {editingId ? "Save changes" : "Add PG"}
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}
