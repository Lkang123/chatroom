import { Client, type IMessage, type StompSubscription } from "@stomp/stompjs";

const WS_URL = "ws://localhost:8080/ws";

export interface ChatMessagePayload {
  content: string;
  tempId: string;
  replyToMessageId?: number;
}

export interface TypingPayload {
  isTyping: boolean;
}

type SubscriptionKey = string;

let stompClient: Client | null = null;
let connectPromise: Promise<void> | null = null;
let subscriptions = new Map<SubscriptionKey, StompSubscription>();
let desiredSubscriptions = new Map<SubscriptionKey, (msg: IMessage) => void>();
let connectWaiters: Array<{ resolve: () => void; reject: (err: Error) => void }> = [];

function ensureClient(): Client {
  if (stompClient) return stompClient;

  const client = new Client({
    brokerURL: WS_URL,
    reconnectDelay: 3000,
  });

  client.onConnect = () => {
    // Re-subscribe on every successful (re)connect.
    subscriptions.forEach((sub) => sub.unsubscribe());
    subscriptions.clear();
    desiredSubscriptions.forEach((handler, destination) => {
      const sub = client.subscribe(destination, handler);
      subscriptions.set(destination, sub);
    });

    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.resolve());
  };

  client.onStompError = (frame) => {
    const err = new Error(frame.headers["message"] || "STOMP error");
    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.reject(err));
  };

  client.onWebSocketError = () => {
    const err = new Error("WebSocket error");
    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.reject(err));
  };

  stompClient = client;
  return client;
}

function keyFor(dest: string): SubscriptionKey {
  return dest;
}

export function useWebSocket() {
  return {
    async connect(token: string): Promise<void> {
      const client = ensureClient();
      if (client.connected) return;
      if (connectPromise) return connectPromise;

      connectPromise = new Promise<void>((resolve, reject) => {
        client.connectHeaders = { Authorization: `Bearer ${token}` };
        connectWaiters.push({ resolve, reject });
        client.activate();
      }).finally(() => {
        connectPromise = null;
      });

      return connectPromise;
    },

    async disconnect(): Promise<void> {
      if (!stompClient) return;
      subscriptions.forEach((sub) => sub.unsubscribe());
      subscriptions.clear();
      desiredSubscriptions.clear();
      await stompClient.deactivate();
      stompClient = null;
      connectPromise = null;
      connectWaiters = [];
    },

    subscribe<T>(
      destination: string,
      onMessage: (data: T) => void
    ): void {
      const client = ensureClient();
      const key = keyFor(destination);
      const handler = (msg: IMessage) => {
        onMessage(JSON.parse(msg.body));
      };

      desiredSubscriptions.set(key, handler);

      if (client.connected) {
        subscriptions.get(key)?.unsubscribe();
        subscriptions.delete(key);
        const sub = client.subscribe(destination, handler);
        subscriptions.set(key, sub);
      }
    },

    unsubscribe(destination: string): void {
      const client = ensureClient();
      const key = keyFor(destination);
      desiredSubscriptions.delete(key);
      if (client.connected) {
        subscriptions.get(key)?.unsubscribe();
        subscriptions.delete(key);
      }
    },

    send(destination: string, body: unknown): void {
      const client = ensureClient();
      if (!client.connected) return;
      client.publish({ destination, body: JSON.stringify(body) });
    },
  };
}
