import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { pgApi, type Pg } from "../api/pg";
import { roomApi, type Room, type RoomRequest } from "../api/rooms";

type FormState = { roomNumber: string; capacity: string; rent: string };
const emptyForm: FormState = { roomNumber: "", capacity: "", rent: "" };

function OccupancyBadge({ occupied, capacity }: { occupied: number; capacity: number }) {
  const full = occupied >= capacity;
  return (
    <span
      className={`px-2.5 py-1 font-mono text-xs uppercase tracking-[0.15em] ${
        full ? "border border-noir-red text-noir-red" : "border border-white/25 text-white/70"
      }`}
    >
      {occupied}/{capacity} {full ? "Full" : "filled"}
    </span>
  );
}

export default function Rooms() {
  const [pgs, setPgs] = useState<Pg[]>([]);
  const [selectedPgId, setSelectedPgId] = useState<number | null>(null);
  const [rooms, setRooms] = useState<Room[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [form, setForm] = useState<FormState>(emptyForm);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    pgApi
      .list()
      .then((data) => {
        setPgs(data);
        if (data.length > 0) setSelectedPgId(data[0].id);
        else setIsLoading(false);
      })
      .catch(() => {
        setError("Couldn't load your PGs.");
        setIsLoading(false);
      });
  }, []);

  const loadRooms = (pgId: number) => {
    setIsLoading(true);
    roomApi
      .listByPg(pgId)
      .then(setRooms)
      .catch(() => setError("Couldn't load rooms for this PG."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => {
    if (selectedPgId !== null) loadRooms(selectedPgId);
  }, [selectedPgId]);

  const openCreate = () => {
    setEditingId(null);
    setForm(emptyForm);
    setFormError(null);
    setModalOpen(true);
  };

  const openEdit = (room: Room) => {
    setEditingId(room.id);
    setForm({ roomNumber: room.roomNumber, capacity: String(room.capacity), rent: String(room.rent) });
    setFormError(null);
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!selectedPgId) return;
    setFormError(null);
    setIsSaving(true);

    const payload: RoomRequest = {
      pgId: selectedPgId,
      roomNumber: form.roomNumber,
      capacity: Number(form.capacity),
      rent: Number(form.rent),
    };

    try {
      if (editingId) {
        await roomApi.update(editingId, payload);
      } else {
        await roomApi.create(payload);
      }
      setModalOpen(false);
      loadRooms(selectedPgId);
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Couldn't save this room. Check the fields and try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleDelete = async (room: Room) => {
    if (!window.confirm(`Delete room "${room.roomNumber}"? This can't be undone.`)) return;
    if (!selectedPgId) return;

    try {
      await roomApi.remove(room.id);
      loadRooms(selectedPgId);
    } catch (err: any) {
      alert(err?.response?.data?.message || "Couldn't delete this room.");
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">Rooms</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            Manage rooms for a property
          </p>
        </div>
        {selectedPgId && <Button onClick={openCreate}>+ Add Room</Button>}
      </div>

      {pgs.length === 0 && !isLoading && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">
            You don't have any PGs yet. Add a PG first, then come back here to add rooms.
          </p>
        </Card>
      )}

      {pgs.length > 0 && (
        <div className="mt-6 max-w-xs">
          <label className="text-sm font-medium text-noir-muted">Property</label>
          <select
            className="mt-1.5 w-full border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
            value={selectedPgId ?? ""}
            onChange={(e) => setSelectedPgId(Number(e.target.value))}
          >
            {pgs.map((pg) => (
              <option key={pg.id} value={pg.id}>
                {pg.name}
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

      {!isLoading && !error && selectedPgId && rooms.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No rooms yet for this PG — add the first one.</p>
        </Card>
      )}

      <div className="mt-6 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {rooms.map((room) => (
          <Card key={room.id}>
            <div className="flex items-start justify-between">
              <p className="font-display text-xl font-bold tracking-tight text-white">Room {room.roomNumber}</p>
              <OccupancyBadge occupied={room.occupied} capacity={room.capacity} />
            </div>
            <p className="mt-2 text-sm text-noir-muted">₹{room.rent.toLocaleString("en-IN")} / month</p>
            <div className="mt-4 flex gap-2">
              <Button variant="secondary" onClick={() => openEdit(room)}>
                Edit
              </Button>
              <Button variant="danger" onClick={() => handleDelete(room)}>
                Delete
              </Button>
            </div>
          </Card>
        ))}
      </div>

      {modalOpen && (
        <Modal title={editingId ? "Edit Room" : "Add Room"} onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            <Input
              label="Room number"
              value={form.roomNumber}
              onChange={(e) => setForm({ ...form, roomNumber: e.target.value })}
              required
            />
            <div className="grid grid-cols-2 gap-4">
              <Input
                label="Capacity (beds)"
                type="number"
                min={1}
                value={form.capacity}
                onChange={(e) => setForm({ ...form, capacity: e.target.value })}
                required
              />
              <Input
                label="Rent (₹/month)"
                type="number"
                min={1}
                value={form.rent}
                onChange={(e) => setForm({ ...form, rent: e.target.value })}
                required
              />
            </div>

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" isLoading={isSaving}>
                {editingId ? "Save changes" : "Add Room"}
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}
