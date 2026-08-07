import api from "./axios";

export interface ChatResponse {
  reply: string;
}

export const aiApi = {
  /**
   * Sends a message to the AI assistant and returns the assistant's reply.
   * The authenticated JWT is attached automatically by the axios interceptor.
   */
  chat: (message: string) =>
    api.post("/ai/chat", { message }).then((r) => r.data.data as ChatResponse),
};
