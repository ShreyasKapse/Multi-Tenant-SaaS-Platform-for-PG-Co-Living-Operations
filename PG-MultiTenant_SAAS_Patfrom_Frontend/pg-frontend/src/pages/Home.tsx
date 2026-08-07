import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";

/* ------------------------------------------------------------------ */
/* Icons (lucide-style inline SVGs)                                    */
/* ------------------------------------------------------------------ */

function ArrowUpRightIcon({ size = 20 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M7 17 17 7" />
      <path d="M7 7h10v10" />
    </svg>
  );
}

function MenuIcon({ size = 24 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <path d="M4 7h16" />
      <path d="M4 12h16" />
      <path d="M4 17h16" />
    </svg>
  );
}

function CloseIcon({ size = 24 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <path d="M18 6 6 18" />
      <path d="m6 6 12 12" />
    </svg>
  );
}

/* ------------------------------------------------------------------ */
/* Cinematic Noir — Home landing page                                  */
/* ------------------------------------------------------------------ */

export default function Home() {
  const heroBgRef = useRef<HTMLDivElement | null>(null);
  const heroHeadingRef = useRef<HTMLHeadingElement | null>(null);
  const heroLabelRef = useRef<HTMLSpanElement | null>(null);
  const manifestoLineRef = useRef<HTMLDivElement | null>(null);
  const [menuOpen, setMenuOpen] = useState(false);

  /* Scroll-linked depth: bg scales 1.0 -> 1.27, heading 1.0 -> 0.89,
     secondary label fades out. */
  useEffect(() => {
    let raf = 0;
    const update = () => {
      raf = 0;
      const y = window.scrollY;
      const vh = window.innerHeight || 1;
      const p = Math.min(Math.max(y / vh, 0), 1);
      if (heroBgRef.current) {
        heroBgRef.current.style.transform = `scale(${1 + p * 0.27})`;
      }
      if (heroHeadingRef.current) {
        heroHeadingRef.current.style.transform = `scale(${1 - p * 0.11})`;
      }
      if (heroLabelRef.current) {
        heroLabelRef.current.style.opacity = `${Math.max(1 - p * 1.5, 0)}`;
      }
    };
    const onScroll = () => {
      if (!raf) raf = requestAnimationFrame(update);
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    update();
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (raf) cancelAnimationFrame(raf);
    };
  }, []);

  /* Reveal-on-scroll for .noir-reveal elements. */
  useEffect(() => {
    const els = Array.from(document.querySelectorAll<HTMLElement>(".noir-reveal"));
    if (!("IntersectionObserver" in window)) {
      els.forEach((el) => el.classList.add("noir-reveal--shown"));
      return;
    }
    const obs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("noir-reveal--shown");
            obs.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.15 }
    );
    els.forEach((el) => obs.observe(el));
    return () => obs.disconnect();
  }, []);

  /* Manifesto horizontal line: width 0 -> 100% on scroll-into-view. */
  useEffect(() => {
    const el = manifestoLineRef.current;
    if (!el) return;
    const obs = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            el.style.width = "100%";
            obs.unobserve(el);
          }
        });
      },
      { threshold: 0.6 }
    );
    obs.observe(el);
    return () => obs.disconnect();
  }, []);

  const scrollTo = (id: string) => {
    setMenuOpen(false);
    if (id === "top") {
      window.scrollTo({ top: 0, behavior: "smooth" });
      return;
    }
    document.getElementById(id)?.scrollIntoView({ behavior: "smooth" });
  };

  return (
    <div className="noir-grain min-h-screen bg-noir-black font-sans text-white">
      <Navbar menuOpen={menuOpen} setMenuOpen={setMenuOpen} scrollTo={scrollTo} />

      {/* ---------- Immersive Hero ---------- */}
      <section
        id="top"
        className="relative flex h-screen min-h-[857px] items-center justify-center overflow-hidden bg-noir-black"
      >
        {/* Layer 1 — background with radial tint, scroll-zooms 1.0 -> 1.27 */}
        <div
          ref={heroBgRef}
          className="noir-radial absolute inset-0 will-change-transform"
          style={{ transform: "scale(1)", transformStyle: "preserve-3d" }}
        />
        {/* faint architectural grid */}
        <div
          className="absolute inset-0 opacity-60"
          style={{
            backgroundImage:
              "linear-gradient(rgba(255,255,255,0.04) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.04) 1px, transparent 1px)",
            backgroundSize: "80px 80px",
          }}
        />

        {/* Layer 2 — centered stack */}
        <div className="relative z-10 flex flex-col items-center px-6 text-center">
          <p className="noir-enter mb-8 font-mono text-sm uppercase tracking-[0.35em] text-noir-muted">
            PG / Management Suite
          </p>

          <h1
            ref={heroHeadingRef}
            className="will-change-transform font-display text-[12vw] font-black leading-none tracking-[-0.03em] text-noir-foreground"
            style={{ transform: "scale(1)", transformStyle: "preserve-3d" }}
          >
            PG MANAGER
            <span
              ref={heroLabelRef}
              className="absolute left-[calc(100%+1rem)] top-2 hidden whitespace-nowrap text-[32px] font-light italic tracking-tight text-noir-muted lg:inline-block"
            >
              owners · managers · tenants
            </span>
          </h1>

          <p className="noir-enter mt-10 max-w-2xl text-xl font-light leading-relaxed text-white/70">
            The operating system for Paying Guest accommodation. Manage rooms, onboard
            tenants, and collect rent online — without the spreadsheet chaos.
          </p>
        </div>

        {/* scroll cue */}
        <div className="absolute bottom-10 left-1/2 z-10 flex -translate-x-1/2 flex-col items-center gap-3">
          <span className="font-mono text-[11px] uppercase tracking-[0.3em] text-noir-muted">
            Scroll
          </span>
          <span className="h-10 w-px bg-white/30" aria-hidden="true" />
        </div>
      </section>

      {/* ---------- About / Project details ---------- */}
      <section id="about" className="scroll-mt-24 bg-noir-black px-6 py-24 md:py-32">
        <div className="mx-auto max-w-6xl">
          <p className="font-mono text-sm uppercase tracking-[0.35em] text-noir-muted">
            About the project
          </p>

          <h2 className="noir-reveal mt-8 text-[8vw] font-black leading-none tracking-[-0.03em] text-white md:text-[7vw]">
            ONE SYSTEM.
            <br />
            <span className="font-light italic text-noir-muted">EVERY ROOM.</span>
          </h2>

          <div className="mt-12 grid grid-cols-1 gap-10 md:grid-cols-2">
            <p className="noir-reveal max-w-xl text-xl font-light leading-relaxed text-noir-foreground/80">
              PG Manager is a full-stack platform purpose-built for Paying Guest
              accommodation. It brings every part of running a PG — rooms, tenants,
              rent collection, and reporting — into a single calm, organized surface.
            </p>
            <p className="noir-reveal max-w-xl text-xl font-light leading-relaxed text-noir-foreground/80">
              Built with React, TypeScript, Tailwind, and a Spring Boot backend, with
              secure role-based access for owners, property managers, wardens, and
              tenants — plus online rent collection powered by Razorpay.
            </p>
          </div>

          {/* stats strip */}
          <div className="noir-reveal mt-20 grid grid-cols-2 gap-px overflow-hidden border border-white/10 bg-white/10 md:grid-cols-4">
            {[
              { value: "4", label: "User roles" },
              { value: "6", label: "Core modules" },
              { value: "24/7", label: "Access" },
              { value: "100%", label: "Rent clarity" },
            ].map((s) => (
              <div key={s.label} className="bg-noir-black px-6 py-10">
                <p className="text-5xl font-black tracking-[-0.03em] text-white">{s.value}</p>
                <p className="mt-2 font-mono text-xs uppercase tracking-[0.25em] text-noir-muted">
                  {s.label}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* ---------- Featured grid (white) ---------- */}
      <section className="bg-noir-white px-6 py-24 text-noir-black md:py-32">
        <div className="mx-auto max-w-6xl">
          <p className="font-mono text-sm uppercase tracking-[0.35em] text-noir-black/50">
            What it does 
          </p>
          <h2 className="noir-reveal mt-6 text-[8vw] font-black leading-none tracking-[-0.03em]">
            SELECTED <span className="font-light italic">WORKS</span>
          </h2>

          <div className="mt-16 grid grid-cols-1 gap-8 md:grid-cols-2">
            {[
              {
                index: "01",
                title: "Room Management",
                desc: "Track occupancy, availability, and room-wise records in real time across every PG you own.",
                bg: "linear-gradient(135deg, #18181b 0%, #27272a 45%, #09090b 100%)",
              },
              {
                index: "02",
                title: "Tenant Onboarding",
                desc: "Digital profiles for every tenant — identity, move-in date, rent agreement — all in one place.",
                bg: "linear-gradient(160deg, #09090b 0%, #18181b 55%, #3f3f46 100%)",
              },
              {
                index: "03",
                title: "Rent & Payments",
                desc: "Collect rent online via Razorpay — UPI, cards, net banking — with instant, verified receipts.",
                bg: "radial-gradient(ellipse at 30% 20%, #27272a 0%, #09090b 70%)",
              },
              {
                index: "04",
                title: "Role Dashboards",
                desc: "Owners, managers, wardens, and tenants each get a focused, role-filtered view of the data.",
                bg: "linear-gradient(200deg, #18181b 0%, #09090b 60%, #27272a 100%)",
              },
            ].map((item, i) => (
              <article
                key={item.title}
                className={`group relative aspect-[16/10] overflow-hidden bg-noir-surface ${
                  i % 2 === 1 ? "md:translate-y-12" : ""
                }`}
              >
                {/* image layer — scales 1.05 on hover */}
                <div
                  className="absolute inset-0 transition-transform duration-700 ease-[cubic-bezier(0.16,1,0.3,1)] group-hover:scale-105"
                  style={{ background: item.bg }}
                />
                {/* grain + vignette over the "image" */}
                <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,rgba(0,0,0,0)_30%,rgba(0,0,0,0.55)_100%)]" />

                {/* info layer — bottom aligned, slides up on hover */}
                <div className="absolute inset-x-0 bottom-0 p-10 transition-transform duration-500 ease-[cubic-bezier(0.16,1,0.3,1)] translate-y-4 group-hover:translate-y-0">
                  <p className="font-mono text-sm text-noir-red">/{item.index}</p>
                  <h3 className="mt-2 text-3xl font-bold tracking-tight text-white md:text-4xl">
                    {item.title}
                  </h3>
                  <p className="mt-3 max-w-sm text-base font-light leading-relaxed text-white/60">
                    {item.desc}
                  </p>
                </div>

                {/* action button — fades in on hover */}
                <div className="absolute bottom-10 right-10 flex h-12 w-12 items-center justify-center rounded-full bg-white text-black opacity-0 transition-opacity duration-300 group-hover:opacity-100">
                  <ArrowUpRightIcon />
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>

      {/* ---------- Manifesto ---------- */}
      <section className="flex h-screen min-h-[600px] flex-col items-center justify-center bg-noir-zinc px-6">
        <h2 className="noir-reveal max-w-6sm text-center text-[5vw] font-medium leading-tight tracking-tight text-white md:text-[6vw]">
          Running a PG shouldn't feel like a second job. We turn scattered rooms,
          tenants, and rent into one calm, organized system.
        </h2>
        <div
          ref={manifestoLineRef}
          className="mt-14 h-px w-0 max-w-[320px] bg-white/30 transition-[width] duration-[1500ms] ease-[cubic-bezier(0.16,1,0.3,1)]"
          style={{ width: 0 }}
        />
        <p className="noir-reveal mt-10 font-mono text-xs uppercase tracking-[0.35em] text-noir-muted">
          — The CDAC-15 Student's ethos —
        </p>
      </section>

      {/* ---------- Contact + Footer ---------- */}
      <ContactFooter scrollTo={scrollTo} />
    </div>
  );
}

/* ------------------------------------------------------------------ */
/* Navbar — fixed, mix-blend-difference, 3rem gap desktop links        */
/* ------------------------------------------------------------------ */

function Navbar({
  menuOpen,
  setMenuOpen,
  scrollTo,
}: {
  menuOpen: boolean;
  setMenuOpen: (open: boolean) => void;
  scrollTo: (id: string) => void;
}) {
  return (
    <>
      <header className="fixed left-0 top-0 z-50 w-full px-6 py-8 mix-blend-difference">
        <div className="flex items-center justify-between">
          <button
            onClick={() => scrollTo("top")}
            className="font-display text-lg font-black tracking-tight text-white"
          >
            PG MANAGER
          </button>

          {/* desktop links — 18px / medium / 3rem gap */}
          <nav className="hidden items-center gap-12 md:flex">
            <button
              onClick={() => scrollTo("about")}
              className="text-[18px] font-medium tracking-tight text-white transition-opacity hover:opacity-60"
            >
              About
            </button>
            <button
              onClick={() => scrollTo("contact")}
              className="text-[18px] font-medium tracking-tight text-white transition-opacity hover:opacity-60"
            >
              Contact Us
            </button>
            <Link
              to="/login"
              className="text-[18px] font-medium tracking-tight text-white transition-opacity hover:opacity-60"
            >
              Login
            </Link>
            <Link
              to="/register"
              className="border border-white/60 px-5 py-2 text-[18px] font-medium tracking-tight text-white transition-colors hover:bg-white hover:text-black"
            >
              Register
            </Link>
          </nav>

          {/* mobile menu button */}
          <button
            onClick={() => setMenuOpen(!menuOpen)}
            className="text-white md:hidden"
            aria-label="Toggle menu"
          >
            <MenuIcon />
          </button>
        </div>
      </header>

      {/* mobile full-screen menu */}
      {menuOpen && (
        <div className="fixed inset-0 z-[60] flex flex-col justify-between bg-noir-black px-6 py-8 text-white md:hidden">
          <div className="flex items-center justify-between">
            <span className="font-display text-lg font-black tracking-tight">PG MANAGER</span>
            <button onClick={() => setMenuOpen(false)} aria-label="Close menu">
              <CloseIcon />
            </button>
          </div>
          <nav className="flex flex-col gap-5">
            {[
              { label: "About", action: () => scrollTo("about") },
              { label: "Contact Us", action: () => scrollTo("contact") },
            ].map((item) => (
              <button
                key={item.label}
                onClick={item.action}
                className="text-left text-4xl font-medium tracking-tight text-white"
              >
                {item.label}
              </button>
            ))}
            <Link
              to="/login"
              onClick={() => setMenuOpen(false)}
              className="text-4xl font-medium tracking-tight text-white"
            >
              Login
            </Link>
            <Link
              to="/register"
              onClick={() => setMenuOpen(false)}
              className="text-4xl font-medium tracking-tight text-noir-red"
            >
              Register
            </Link>
          </nav>
          <p className="font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            © {new Date().getFullYear()} PG Manager
          </p>
        </div>
      )}
    </>
  );
}

/* ------------------------------------------------------------------ */
/* Contact + Footer — ghost #fafafa, 12vw "START A PROJECT", 3-col     */
/* ------------------------------------------------------------------ */

function ContactFooter({ scrollTo }: { scrollTo: (id: string) => void }) {
  return (
    <footer id="contact" className="scroll-mt-24 bg-noir-ghost px-6 py-20 text-noir-black">
      <div className="mx-auto max-w-6xl">
        {/* top — full-width START A PROJECT */}
        <button
          onClick={() => scrollTo("top")}
          className="block w-full border-b border-noir-black/20 pb-6 text-left text-[12vw] font-black uppercase leading-none tracking-[-0.03em] transition-colors hover:text-noir-red"
        >
          Start a project
        </button>

        {/* bottom — 3-column grid */}
        <div className="mt-16 grid grid-cols-1 gap-12 md:grid-cols-3">
          <div>
            <p className="font-mono text-xs uppercase tracking-[0.3em] text-noir-black/50">
              {/* Social */}
            </p>
            {/* <ul className="mt-6 flex flex-col gap-3">
              {socials.map((s) => (
                <li key={s.label}>
                  <a
                    href={s.href}
                    target="_blank"
                    rel="noreferrer"
                    className="noir-wavy text-lg font-medium tracking-tight text-noir-black"
                  >
                    {s.label}
                  </a>
                </li>
              ))}
            </ul> */}
          </div>

          <div>
            <p className="font-mono text-xs uppercase tracking-[0.3em] text-noir-black/50">
              Contact
            </p>
            <a
              href="mailto:hello@pgmanager.in"
              className="mt-6 block text-3xl font-medium tracking-tight text-noir-black transition-colors hover:text-noir-red"
            >
             teamcdac15@gmail.com
            </a>
            <a
              href="mailto:support@pgmanager.in"
              className="mt-2 block text-base font-light text-noir-black/60 transition-colors hover:text-noir-red"
            >
              {/* support@pgmanager.in  */}
            </a>
          </div>

          <div className="flex flex-col items-start justify-end gap-2 md:items-end">
            <p className="font-mono text-xs uppercase tracking-[0.3em] text-noir-black/50">
              © {new Date().getFullYear()} PG Manager
            </p>
            <p className="text-sm font-light text-noir-black/60">
              All rights reserved.
            </p>
          </div>
        </div>
      </div>
    </footer>
  );
}

