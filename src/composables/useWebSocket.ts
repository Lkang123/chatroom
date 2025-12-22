import { Client, type IMessage, type StompSubscription } from "@stomp/stompjs";

const env = (import.meta as any).env || {};
const WS_URL =
  env.VITE_WS_URL ||
  (env.DEV ? "ws://localhost:8080/ws" : `${location.protocol === "https:" ? "wss" : "ws"}://${location.host}/ws`);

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
let desiredSubscriptions = new Map<SubscriptionKey, Set<(data: any) => void>>();
let connectWaiters: Array<{ resolve: () => void; reject: (err: Error) => void }> = [];
let presenceTimer: ReturnType<typeof setInterval> | null = null;

function isTransportOpen(client: Client): boolean {
  const ws = client.webSocket;
  // WebSocket is a browser global in this app.
  return Boolean(ws && ws.readyState === WebSocket.OPEN);
}

function ensureClient(): Client {
  if (stompClient) return stompClient;

  const client = new Client({
    brokerURL: WS_URL,
    reconnectDelay: 3000,
    heartbeatIncoming: 20000,
    heartbeatOutgoing: 20000,
  });

  const stopPresenceHeartbeat = () => {
    if (presenceTimer) clearInterval(presenceTimer);
    presenceTimer = null;
  };

  const startPresenceHeartbeat = () => {
    stopPresenceHeartbeat();
    presenceTimer = setInterval(() => {
      if (!client.connected || !isTransportOpen(client)) return;
      try {
        client.publish({ destination: "/app/presence/ping", body: "{}" });
      } catch {
        // Ignore send errors during close race; reconnect will recover.
      }
    }, 20000);
  };

  client.onConnect = () => {
    // Re-subscribe on every successful (re)connect.
    // Do NOT call old sub.unsubscribe() here; the previous connection is already gone,
    // and attempting to UNSUBSCRIBE can throw when the transport is closing.
    subscriptions.clear();
    desiredSubscriptions.forEach((handlers, destination) => {
      if (!handlers || handlers.size === 0) return;
      try {
        const sub = client.subscribe(destination, (msg: IMessage) => {
          const parsed = msg.body ? JSON.parse(msg.body) : null;
          handlers.forEach((h) => h(parsed));
        });
        subscriptions.set(destination, sub);
      } catch {
        // Ignore subscribe errors during close race; reconnect will recover.
      }
    });

    startPresenceHeartbeat();

    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.resolve());
  };

  client.onStompError = (frame) => {
    const err = new Error(frame.headers["message"] || "STOMP error");
    stopPresenceHeartbeat();
    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.reject(err));
  };

  client.onWebSocketError = () => {
    const err = new Error("WebSocket error");
    stopPresenceHeartbeat();
    const waiters = connectWaiters;
    connectWaiters = [];
    waiters.forEach((w) => w.reject(err));
  };

  client.onWebSocketClose = () => {
    stopPresenceHeartbeat();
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
      if (client.active) {
        connectPromise = new Promise<void>((resolve, reject) => {
          connectWaiters.push({ resolve, reject });
        }).finally(() => {
          connectPromise = null;
        });
        return connectPromise;
      }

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
      subscriptions.clear();
      desiredSubscriptions.clear();
      if (presenceTimer) clearInterval(presenceTimer);
      presenceTimer = null;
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
      const set = desiredSubscriptions.get(key) || new Set<(data: any) => void>();
      set.add(onMessage as any);
      desiredSubscriptions.set(key, set);

      if (client.connected && isTransportOpen(client) && !subscriptions.has(key)) {
        try {
          const sub = client.subscribe(destination, (msg: IMessage) => {
            const parsed = msg.body ? JSON.parse(msg.body) : null;
            const handlers = desiredSubscriptions.get(key);
            if (!handlers || handlers.size === 0) return;
            handlers.forEach((h) => h(parsed));
          });
          subscriptions.set(key, sub);
        } catch {
          // Ignore subscribe errors during close race; reconnect will recover.
        }
      }
    },

    unsubscribe(destination: string): void {
      const client = ensureClient();
      const key = keyFor(destination);
      desiredSubscriptions.delete(key);
      if (client.connected && isTransportOpen(client)) {
        try {
          subscriptions.get(key)?.unsubscribe();
        } catch {
          // Ignore unsubscribe errors during close race.
        }
      }
      subscriptions.delete(key);
    },

    send(destination: string, body: unknown): void {
      const client = ensureClient();
      if (!client.connected || !isTransportOpen(client)) return;
      try {
        client.publish({ destination, body: JSON.stringify(body) });
      } catch {
        // Ignore send errors during close race; reconnect will recover.
      }
    },
  };
}
