import { useState, type FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { Button } from "../components/ui/Button";
import { Input } from "../components/ui/Input";

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const from = (location.state as { from?: Location })?.from?.pathname || "/dashboard";

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setIsLoading(true);

    try {
      await login(email, password);
      // If navigated here from a protected route, respect the original destination.
      // Otherwise, redirect based on role (fetched inside login -> fetchCurrentUser).
      if (from !== "/dashboard" && from !== "/") {
        navigate(from, { replace: true });
      } else {
        // user is set inside login(); read role via useAuth hook – but we need
        // the updated user. A simple solution: use /dashboard which re-redirects.
        navigate("/dashboard", { replace: true });
      }
    } catch (err: any) {
      setError(err.response?.data?.message || "Login failed. Check your credentials.");
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="noir-grain flex min-h-screen items-center justify-center bg-noir-black px-4">
      <div className="w-full max-w-sm">
        <div className="mb-8 text-center">
          <p className="font-display text-3xl font-black tracking-tight text-white">PG MANAGER</p>
          <p className="mt-2 font-mono text-xs uppercase tracking-[0.35em] text-noir-muted">
            Sign in to your account
          </p>
        </div>

        <div className="border border-white/10 bg-noir-surface p-8">
          <form onSubmit={handleSubmit} className="flex flex-col gap-5">
            <Input
              label="Email"
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
            <Input
              label="Password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />

            {error && (
              <p role="alert" className="border border-noir-red px-3 py-2 text-sm text-noir-red">
                {error}
              </p>
            )}

            <Button type="submit" isLoading={isLoading} className="mt-1 w-full">
              Sign in
            </Button>
          </form>
        </div>

        <p className="mt-6 text-center text-sm text-noir-muted">
          Don't have an account?{" "}
          <Link to="/register" className="font-medium text-noir-red hover:underline">
            Register
          </Link>
        </p>
      </div>
    </div>
  );
}
