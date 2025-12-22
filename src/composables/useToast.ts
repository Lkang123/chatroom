import { ref } from "vue";

export type ToastKind = "info" | "success" | "error";

export interface Toast {
  id: string;
  kind: ToastKind;
  message: string;
  detail?: string;
  timeoutMs: number;
}

const toasts = ref<Toast[]>([]);
const timers = new Map<string, ReturnType<typeof setTimeout>>();

// Product decision:
// - Keep global toasts only for errors.
// - Success/info should be reflected by UI state changes (button loading, list updates, etc.).
const ENABLE_NON_ERROR_TOASTS = false;

function makeId(): string {
  const maybeCrypto = globalThis.crypto as undefined | { randomUUID?: () => string };
  if (maybeCrypto?.randomUUID) return maybeCrypto.randomUUID();
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function push(kind: ToastKind, message: string, detail?: string, timeoutMs = 3500): string {
  if (kind !== "error" && !ENABLE_NON_ERROR_TOASTS) return "";
  const id = makeId();
  const toast: Toast = { id, kind, message, detail, timeoutMs };
  toasts.value = [toast, ...toasts.value].slice(0, 3);

  if (timeoutMs > 0) {
    const timer = setTimeout(() => dismiss(id), timeoutMs);
    timers.set(id, timer);
  }

  return id;
}

function dismiss(id: string) {
  const timer = timers.get(id);
  if (timer) clearTimeout(timer);
  timers.delete(id);
  toasts.value = toasts.value.filter((t) => t.id !== id);
}

export function useToast() {
  return {
    toasts,
    info: (message: string, detail?: string, timeoutMs?: number) =>
      push("info", message, detail, timeoutMs),
    success: (message: string, detail?: string, timeoutMs?: number) =>
      push("success", message, detail, timeoutMs),
    error: (message: string, detail?: string, timeoutMs?: number) =>
      push("error", message, detail, timeoutMs),
    dismiss,
  };
}
