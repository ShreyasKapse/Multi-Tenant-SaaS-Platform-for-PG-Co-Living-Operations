import { useEffect, useRef, useState, type FormEvent } from "react";
import { Button } from "../components/ui/Button";
import { aiApi } from "../api/ai";

interface Message {
  role: "user" | "assistant";
  content: string;
}

const SUGGESTIONS: Record<string, string[]> = {
  TENANT: [
    "When is my rent due?",
    "What is my room number?",
    "Show my payment history",
    "What is the status of my complaints?",
  ],
  OWNER: [
    "How many vacant rooms do I have?",
    "What is my total rent collected?",
    "Show pending complaints",
    "How many tenants do I have?",
  ],
  default: [
    "How many tenants do I have?",
    "Show pending complaints",
    "What is my rent collection?",
  ],
};

export default function AiChat() {
  const [messages, setMessages] = useState<Message[]>([]);
  const [input, setInput] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const bottomRef = useRef<HTMLDivElement | null>(null);

  const role = (JSON.parse(localStorage.getItem("pg_user") || "null")?.role as string) || "default";
  const suggestions = SUGGESTIONS[role] || SUGGESTIONS.default;

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, isLoading]);

  const handleSend = async (text?: string) => {
    const message = (text ?? input).trim();
    if (!message || isLoading) return;

    setInput("");
    setError(null);
    setMessages((prev) => [...prev, { role: "user", content: message }]);
    setIsLoading(true);

    try {
      const response = await aiApi.chat(message);
      setMessages((prev) => [...prev, { role: "assistant", content: response.reply }]);
    } catch (err: any) {
      setError(err?.response?.data?.message || "The AI assistant could not be reached. Please try again.");
    } finally {
      setIsLoading(false);
    }
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    handleSend();
  };

  return (
    <div className="flex h-full flex-col">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-3xl font-black tracking-tight text-white">AI Assistant</h1>
          <p className="mt-1 font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
            Your PG Management assistant — answers with real data
          </p>
        </div>
      </div>

      {/* Chat window */}
      <div className="mt-6 flex min-h-[60vh] flex-1 flex-col border border-white/10 bg-noir-surface">
        <div className="flex-1 space-y-4 overflow-y-auto p-6">
          {messages.length === 0 && (
            <div className="flex h-full flex-col items-center justify-center text-center">
              <p className="font-mono text-xs uppercase tracking-[0.3em] text-noir-muted">
                Ask me anything about your PG
              </p>
              <div className="mt-6 grid max-w-md grid-cols-1 gap-3 sm:grid-cols-2">
                {suggestions.map((s) => (
                  <button
                    key={s}
                    onClick={() => handleSend(s)}
                    className="border border-white/10 bg-noir-black px-4 py-3 text-left text-sm text-noir-muted transition-colors hover:border-noir-red hover:text-white"
                  >
                    {s}
                  </button>
                ))}
              </div>
            </div>
          )}

          {messages.map((msg, i) => (
            <div
              key={i}
              className={`flex ${msg.role === "user" ? "justify-end" : "justify-start"}`}
            >
              <div
                className={`max-w-[80%] whitespace-pre-line text-sm leading-relaxed ${
                  msg.role === "user"
                    ? "bg-noir-red px-4 py-3 text-white"
                    : "border border-white/10 bg-noir-black px-4 py-3 text-noir-foreground"
                }`}
              >
                {msg.content}
              </div>
            </div>
          ))}

          {isLoading && (
            <div className="flex justify-start">
              <div className="border border-white/10 bg-noir-black px-4 py-3 text-sm text-noir-muted">
                Thinking…
              </div>
            </div>
          )}

          <div ref={bottomRef} />
        </div>

        {error && (
          <div className="border-t border-white/10 px-6 py-3">
            <p className="text-sm text-noir-red">{error}</p>
          </div>
        )}

        <form onSubmit={handleSubmit} className="flex gap-3 border-t border-white/10 p-4">
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask about rent, rooms, tenants, complaints…"
            className="flex-1 border border-white/20 bg-noir-black px-3.5 py-2.5 text-sm text-white placeholder:text-noir-muted/50 focus:border-noir-red focus:outline-none focus:ring-1 focus:ring-noir-red"
          />
          <Button type="submit" isLoading={isLoading} disabled={!input.trim()}>
            Send
          </Button>
        </form>
      </div>
    </div>
  );
}
