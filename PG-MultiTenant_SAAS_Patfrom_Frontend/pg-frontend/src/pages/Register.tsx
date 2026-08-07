import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth, type UserRole } from "../context/AuthContext";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";

const REGISTERABLE_ROLES: { value: UserRole; label: string }[] = [
  { value: "OWNER", label: "PG Owner" },
  // { value: "PROPERTY_MANAGER", label: "Property Manager" },
  // { value: "WARDEN", label: "Warden" },
  { value: "TENANT", label: "Tenant" },
];

export default function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: "",
    email: "",
    mobile: "",
    password: "",
    role: "OWNER" as UserRole,
  });
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const handleChange = (field: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) => {
    setForm((prev) => ({ ...prev, [field]: e.target.value }));
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setIsLoading(true);

    try {
      await register(form);
      navigate("/login");
    } catch (err: any) {
      setError(err.response?.data?.message || "Registration failed. Please try again.");
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="noir-grain flex min-h-screen items-center justify-center bg-noir-black px-4 py-10">
      <div className="w-full max-w-sm">
        <div className="mb-8 text-center">
          <p className="font-display text-3xl font-black tracking-tight text-white">PG MANAGER</p>
          <p className="mt-2 font-mono text-xs uppercase tracking-[0.35em] text-noir-muted">
            Create your account
          </p>
        </div>

        <div className="border border-white/10 bg-noir-surface p-8">
          <form onSubmit={handleSubmit} className="flex flex-col gap-5">
            <Input label="Full name" required value={form.fullName} onChange={handleChange("fullName")} />
            <Input label="Email" type="email" required value={form.email} onChange={handleChange("email")} />
            <Input
              label="Mobile number"
              type="tel"
              placeholder="9876543210"
              required
              value={form.mobile}
              onChange={handleChange("mobile")}
            />
            <Input
              label="Password"
              type="password"
              required
              value={form.password}
              onChange={handleChange("password")}
            />

            <div className="flex flex-col gap-1.5">
              <label htmlFor="role" className="text-sm font-medium text-noir-muted">
                I am a
              </label>
              <select
                id="role"
                value={form.role}
                onChange={(e) => setForm((prev) => ({ ...prev, role: e.target.value as UserRole }))}
                className="border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
              >
                {REGISTERABLE_ROLES.map((r) => (
                  <option key={r.value} value={r.value}>
                    {r.label}
                  </option>
                ))}
              </select>
            </div>

            {error && (
              <p role="alert" className="border border-noir-red px-3 py-2 text-sm text-noir-red">
                {error}
              </p>
            )}

            <Button type="submit" isLoading={isLoading} className="mt-1 w-full">
              Create account
            </Button>
          </form>
        </div>

        <p className="mt-6 text-center text-sm text-noir-muted">
          Already have an account?{" "}
          <Link to="/login" className="font-medium text-noir-red hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
