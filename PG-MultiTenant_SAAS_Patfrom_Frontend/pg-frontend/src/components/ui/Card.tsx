import { type HTMLAttributes } from "react";

interface CardProps extends HTMLAttributes<HTMLDivElement> {
  tab?: "accent" | "teal" | "danger";
}

export function Card({ tab = "accent", className = "", children, ...props }: CardProps) {
  const tabClass =
    tab === "teal" ? "ledger-card--teal" : tab === "danger" ? "ledger-card--danger" : "";

  return (
    <div className={`ledger-card ${tabClass} ${className}`} {...props}>
      {children}
    </div>
  );
}
