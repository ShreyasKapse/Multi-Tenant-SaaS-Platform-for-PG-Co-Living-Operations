/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      colors: {
        ink: {
          DEFAULT: "#1E2235",
          soft: "#4B5170",
        },
        paper: "#F1EEE7",
        surface: "#FFFFFF",
        border: "#E2DFD6",
        accent: {
          DEFAULT: "#D98E2B",
          deep: "#B36F1A",
          soft: "#F4DFB8",
        },
        teal: {
          DEFAULT: "#2B7A78",
          soft: "#D9EDEC",
        },
        success: {
          DEFAULT: "#2F855A",
          soft: "#DCEEE3",
        },
        danger: {
          DEFAULT: "#B4483C",
          soft: "#F5DEDB",
        },
        noir: {
          black: "#000000",
          zinc: "#09090b",
          surface: "#18181b",
          white: "#FFFFFF",
          ghost: "#fafafa",
          foreground: "#e5e5e5",
          muted: "#888888",
          red: "#ef4444",
        },
      },
      fontFamily: {
        display: ["Archivo", "ui-sans-serif", "system-ui", "sans-serif"],
        sans: ["Archivo", "ui-sans-serif", "system-ui", "sans-serif"],
        mono: ["IBM Plex Mono", "ui-monospace", "monospace"],
      },
      borderRadius: {
        card: "0px",
      },
      boxShadow: {
        card: "none",
      },
    },
  },
  plugins: [],
};
