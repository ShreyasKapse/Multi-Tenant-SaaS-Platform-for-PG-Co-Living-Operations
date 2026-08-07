import { type InputHTMLAttributes, forwardRef } from "react";

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
  error?: string;
}

export const Input = forwardRef<HTMLInputElement, InputProps>(
  ({ label, error, id, className = "", ...props }, ref) => {
    const inputId = id ?? label.toLowerCase().replace(/\s+/g, "-");

    return (
      <div className="flex flex-col gap-1.5">
        <label htmlFor={inputId} className="text-sm font-medium text-noir-muted">
          {label}
        </label>
        <input
          ref={ref}
          id={inputId}
          className={`border bg-noir-black px-3.5 py-2.5 text-sm text-white placeholder:text-noir-muted/50 focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red ${
            error ? "border-noir-red" : "border-white/20"
          } ${className}`}
          aria-invalid={!!error}
          aria-describedby={error ? `${inputId}-error` : undefined}
          {...props}
        />
        {error && (
          <span id={`${inputId}-error`} className="text-xs text-noir-red">
            {error}
          </span>
        )}
      </div>
    );
  }
);

Input.displayName = "Input";
