<template>
  <div
    class="pointer-events-none fixed inset-0 z-50 flex items-center justify-center p-4"
    aria-live="polite"
    aria-relevant="additions"
  >
    <div class="flex w-[380px] max-w-[calc(100vw-2rem)] flex-col items-center gap-2">
      <TransitionGroup name="toast">
        <div
          v-for="t in toasts"
          :key="t.id"
          class="pointer-events-auto relative w-full overflow-hidden rounded-2xl border px-4 py-3 shadow-lg shadow-slate-900/10 backdrop-blur-md"
          :class="toastCardClass(t.kind)"
          role="status"
        >
          <div class="absolute left-0 top-0 h-full w-1" :class="toastAccentClass(t.kind)" />
          <div class="flex items-center gap-3">
            <div
              class="flex h-9 w-9 flex-none items-center justify-center rounded-full border"
              :class="toastIconBgClass(t.kind)"
            >
              <component :is="toastIcon(t.kind)" class="h-5 w-5" :class="toastIconClass(t.kind)" />
            </div>
            <div class="min-w-0 flex-1">
              <div class="text-sm font-semibold leading-5">
                {{ t.message }}
              </div>
              <div v-if="t.detail" class="mt-1 text-xs leading-5" :class="toastDetailClass()">
                {{ t.detail }}
              </div>
            </div>
            <button
              type="button"
              class="pointer-events-auto flex h-9 w-9 flex-none items-center justify-center rounded-full transition"
              :class="toastCloseClass()"
              aria-label="关闭提示"
              @click="dismiss(t.id)"
            >
              <PhX class="h-4 w-4" />
            </button>
          </div>
        </div>
      </TransitionGroup>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ToastKind } from "../composables/useToast";
import { useToast } from "../composables/useToast";
import { useDarkMode } from "../composables/useDarkMode";
import { PhCheckCircle, PhInfo, PhX, PhXCircle } from "@phosphor-icons/vue";

const { toasts, dismiss } = useToast();
const { isDark } = useDarkMode();

function toastCardClass(kind: ToastKind) {
  if (isDark.value) {
    switch (kind) {
      case "success":
        return "border-[#232832] bg-[#12151c]/92 text-slate-100";
      case "error":
        return "border-[#232832] bg-[#12151c]/92 text-slate-100";
      default:
        return "border-[#232832] bg-[#12151c]/92 text-slate-100";
    }
  }
  switch (kind) {
    case "success":
      return "border-emerald-200/80 bg-white/95 text-slate-900";
    case "error":
      return "border-rose-200/80 bg-white/95 text-slate-900";
    default:
      return "border-slate-200/80 bg-white/95 text-slate-900";
  }
}

function toastAccentClass(kind: ToastKind) {
  if (isDark.value) {
    switch (kind) {
      case "success":
        return "bg-sky-400";
      case "error":
        return "bg-rose-500";
      default:
        return "bg-slate-600";
    }
  }
  switch (kind) {
    case "success":
      return "bg-emerald-400";
    case "error":
      return "bg-rose-400";
    default:
      return "bg-slate-300";
  }
}

function toastIcon(kind: ToastKind) {
  switch (kind) {
    case "success":
      return PhCheckCircle;
    case "error":
      return PhXCircle;
    default:
      return PhInfo;
  }
}

function toastIconClass(kind: ToastKind) {
  if (isDark.value) {
    switch (kind) {
      case "success":
        return "text-sky-300";
      case "error":
        return "text-rose-300";
      default:
        return "text-slate-300";
    }
  }
  switch (kind) {
    case "success":
      return "text-emerald-600";
    case "error":
      return "text-rose-600";
    default:
      return "text-slate-600";
  }
}

function toastIconBgClass(kind: ToastKind) {
  if (isDark.value) {
    switch (kind) {
      case "success":
        return "border-[#232832] bg-sky-400/10";
      case "error":
        return "border-[#232832] bg-rose-500/10";
      default:
        return "border-[#232832] bg-slate-700/25";
    }
  }
  switch (kind) {
    case "success":
      return "border-slate-200/70 bg-emerald-50/80";
    case "error":
      return "border-slate-200/70 bg-rose-50/80";
    default:
      return "border-slate-200/70 bg-slate-100/80";
  }
}

function toastDetailClass() {
  return isDark.value ? "text-slate-300" : "text-slate-600";
}

function toastCloseClass() {
  return isDark.value
    ? "text-slate-500 hover:bg-[#1a1f29] hover:text-slate-200"
    : "text-slate-400 hover:bg-slate-100 hover:text-slate-600";
}
</script>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.18s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.98);
}
</style>
