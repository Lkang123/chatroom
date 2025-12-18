<template>
  <div
    class="pointer-events-none fixed inset-0 z-50 flex items-center justify-center"
  >
    <div class="flex w-[360px] max-w-[calc(100vw-2rem)] flex-col gap-2">
      <TransitionGroup name="toast">
        <div
          v-for="t in toasts"
          :key="t.id"
          class="pointer-events-auto rounded-xl border px-3 py-2 shadow-lg backdrop-blur-md"
          :class="toastClass(t.kind)"
        >
          <div class="flex items-start gap-2">
            <div class="min-w-0 flex-1">
              <div class="text-sm font-semibold leading-5">
                {{ t.message }}
              </div>
              <div v-if="t.detail" class="mt-0.5 text-xs leading-5 opacity-90">
                {{ t.detail }}
              </div>
            </div>
          </div>
        </div>
      </TransitionGroup>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { ToastKind } from "../composables/useToast";
import { useToast } from "../composables/useToast";

const { toasts } = useToast();

function toastClass(kind: ToastKind) {
  switch (kind) {
    case "success":
      return "border-emerald-200 bg-emerald-50 text-emerald-900 dark:border-emerald-900/50 dark:bg-emerald-900/20 dark:text-emerald-100";
    case "error":
      return "border-rose-200 bg-rose-50 text-rose-900 dark:border-rose-900/50 dark:bg-rose-900/20 dark:text-rose-100";
    default:
      return "border-slate-200 bg-white/90 text-slate-900 dark:border-slate-700/60 dark:bg-slate-900/80 dark:text-slate-100";
  }
}
</script>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.15s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(6px) scale(0.98);
}
</style>
