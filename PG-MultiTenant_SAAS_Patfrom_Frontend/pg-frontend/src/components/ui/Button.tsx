import { type ButtonHTMLAttributes, forwardRef } from "react";

type Variant = "primary" | "secondary" | "ghost" | "danger";

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  isLoading?: boolean;
}

const variantClasses: Record<Variant, string> = {
  primary: "bg-white text-black hover:bg-noir-red hover:text-white disabled:bg-noir-surface disabled:text-noir-muted",
  secondary: "bg-transparent text-white border border-white/30 hover:border-white hover:bg-white hover:text-black",
  ghost: "bg-transparent text-noir-muted hover:bg-white/5 hover:text-white",
  danger: "bg-noir-red text-white hover:opacity-90",
};

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ variant = "primary", isLoading, className = "", children, disabled, ...props }, ref) => {
    return (
      <button
        ref={ref}
        disabled={disabled || isLoading}
        className={`inline-flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-medium transition-colors disabled:cursor-not-allowed ${variantClasses[variant]} ${className}`}
        {...props}
      >
        {isLoading ? "Please wait…" : children}
      </button>
    );
  }
);

Button.displayName = "Button";
