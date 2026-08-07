import { useEffect, useState, type FormEvent } from "react";
import { Card } from "../components/ui/Card";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";
import { Modal } from "../components/ui/Modal";
import { useAuth } from "../context/AuthContext";
import { complaintApi, type Complaint } from "../api/complaints";

export default function Complaints() {
  const { user } = useAuth();
  const isTenant = user?.role === "TENANT";

  const [complaints, setComplaints] = useState<Complaint[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Tenant form state
  const [modalOpen, setModalOpen] = useState(false);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const loadComplaints = () => {
    setIsLoading(true);
    const apiCall = isTenant ? complaintApi.listMyComplaints() : complaintApi.listForOwner();
    apiCall
      .then(setComplaints)
      .catch(() => setError("Failed to load complaints."))
      .finally(() => setIsLoading(false));
  };

  useEffect(() => {
    loadComplaints();
  }, [isTenant]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    setIsSaving(true);

    try {
      await complaintApi.raise({ title, description });
      setTitle("");
      setDescription("");
      setModalOpen(false);
      loadComplaints();
    } catch (err: any) {
      setFormError(err?.response?.data?.message || "Failed to raise complaint. Try again.");
    } finally {
      setIsSaving(false);
    }
  };

  const handleResolve = async (id: number) => {
    if (!window.confirm("Mark this complaint as resolved?")) return;

    try {
      await complaintApi.resolve(id);
      loadComplaints();
    } catch (err: any) {
      alert(err?.response?.data?.message || "Failed to resolve complaint.");
    }
  };

  return (
    <div>
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">Complaints</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            {isTenant
              ? "Track your issues and service requests"
              : "Resolve service requests from your tenants"}
          </p>
        </div>
        {isTenant && (
          <Button onClick={() => setModalOpen(true)}>
            + Raise Complaint
          </Button>
        )}
      </div>

      {isLoading && <p className="mt-8 text-sm text-noir-muted">Loading complaints...</p>}

      {error && (
        <Card tab="danger" className="mt-8">
          <p className="text-sm text-noir-red">{error}</p>
        </Card>
      )}

      {!isLoading && !error && complaints.length === 0 && (
        <Card className="mt-8">
          <p className="text-sm text-noir-muted">No complaints filed.</p>
        </Card>
      )}

      {!isLoading && complaints.length > 0 && (
        <div className="mt-6 flex flex-col gap-4">
          {complaints.map((complaint) => (
            <div
              key={complaint.id}
              className={`border border-white/10 p-5 bg-noir-surface relative transition-all ${
                complaint.status === "RESOLVED" ? "opacity-75" : ""
              }`}
            >
              {/* Tab indicator */}
              <div
                className={`absolute top-0 left-6 h-1 w-12 ${
                  complaint.status === "RESOLVED" ? "bg-noir-foreground" : "bg-noir-red"
                }`}
              />

              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-4">
                <div>
                  <div className="flex items-center gap-3">
                    <h3 className="text-lg font-bold text-white">{complaint.title}</h3>
                    <span
                      className={`px-2 py-0.5 text-xs font-mono tracking-wider ${
                        complaint.status === "RESOLVED"
                          ? "bg-white/10 text-noir-muted"
                          : "bg-noir-red/20 text-noir-red border border-noir-red/30"
                      }`}
                    >
                      {complaint.status}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-noir-muted font-mono">
                    Raised on {complaint.createdAt ? new Date(complaint.createdAt).toLocaleDateString() : "Unknown"}
                  </p>
                  
                  {!isTenant && (
                    <div className="mt-2 text-xs font-mono text-noir-muted border-l-2 border-white/10 pl-3 py-1">
                      Raised by: <span className="text-white">{complaint.tenantName}</span> ({complaint.tenantPhone})<br />
                      Room: <span className="text-white">{complaint.roomNumber}</span>, PG: <span className="text-white">{complaint.pgName}</span>
                    </div>
                  )}

                  <p className="mt-3 text-sm text-white/90 whitespace-pre-line leading-relaxed">
                    {complaint.description}
                  </p>
                </div>

                {!isTenant && complaint.status === "PENDING" && (
                  <Button
                    onClick={() => handleResolve(complaint.id)}
                    className="self-start sm:self-center font-mono text-xs uppercase"
                  >
                    Resolve
                  </Button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {modalOpen && (
        <Modal title="Raise Complaint" onClose={() => setModalOpen(false)}>
          <form className="flex flex-col gap-4" onSubmit={handleSubmit}>
            <Input
              label="Issue Title"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. WiFi not working"
              required
            />
            <div className="flex flex-col gap-1.5">
              <label className="text-sm font-medium text-noir-muted">Details</label>
              <textarea
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red min-h-[120px]"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Describe your issue in detail so we can help."
                required
              />
            </div>

            {formError && <p className="text-sm text-noir-red">{formError}</p>}

            <div className="mt-2 flex justify-end gap-2">
              <Button type="button" variant="ghost" onClick={() => setModalOpen(false)}>
                Cancel
              </Button>
              <Button type="submit" isLoading={isSaving}>
                Submit Complaint
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}
