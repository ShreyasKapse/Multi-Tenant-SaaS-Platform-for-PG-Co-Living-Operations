import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import Login from "./Login";
import * as AuthContextModule from "../context/AuthContext";

describe("Login", () => {
  it("calls login with the entered credentials and shows no error on success", async () => {
    const login = vi.fn().mockResolvedValue(undefined);
    vi.spyOn(AuthContextModule, "useAuth").mockReturnValue({
      login,
      user: null,
      isAuthenticated: false,
      isLoading: false,
      register: vi.fn(),
      logout: vi.fn(),
    } as any);

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <Login />
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText("Email"), "owner@example.com");
    await user.type(screen.getByLabelText("Password"), "Secret@123");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    await waitFor(() => {
      expect(login).toHaveBeenCalledWith("owner@example.com", "Secret@123");
    });

    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("shows the backend's error message when login fails", async () => {
    const login = vi.fn().mockRejectedValue({
      response: { data: { message: "Invalid Password" } },
    });
    vi.spyOn(AuthContextModule, "useAuth").mockReturnValue({
      login,
      user: null,
      isAuthenticated: false,
      isLoading: false,
      register: vi.fn(),
      logout: vi.fn(),
    } as any);

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <Login />
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText("Email"), "owner@example.com");
    await user.type(screen.getByLabelText("Password"), "wrong-password");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid Password");
  });

  it("falls back to a generic message when the backend gives no message", async () => {
    const login = vi.fn().mockRejectedValue(new Error("network down"));
    vi.spyOn(AuthContextModule, "useAuth").mockReturnValue({
      login,
      user: null,
      isAuthenticated: false,
      isLoading: false,
      register: vi.fn(),
      logout: vi.fn(),
    } as any);

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <Login />
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText("Email"), "owner@example.com");
    await user.type(screen.getByLabelText("Password"), "whatever");
    await user.click(screen.getByRole("button", { name: /sign in/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Login failed. Check your credentials.");
  });

  it("requires both fields before the browser allows submission", () => {
    render(
      <MemoryRouter>
        <Login />
      </MemoryRouter>
    );

    expect(screen.getByLabelText("Email")).toBeRequired();
    expect(screen.getByLabelText("Password")).toBeRequired();
  });
});
