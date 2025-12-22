<template>
  <Teleport to="body">
    <Transition name="fade">
      <div
        v-if="visible"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        @click.self="handleCancel"
      >
        <Transition name="scale">
          <div
            v-if="visible"
            class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-5 shadow-xl dark:border-[#232832] dark:bg-[#12151c]"
            @click.stop
          >
            <div class="mb-4 flex items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="text-sm font-semibold text-slate-900 dark:text-slate-100">{{ title }}</div>
                <div v-if="description" class="mt-1 text-xs text-slate-500 dark:text-slate-400">
                  {{ description }}
                </div>
              </div>
              <button
                type="button"
                class="flex h-9 w-9 items-center justify-center rounded-full text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:text-slate-500 dark:hover:bg-[#1a1f29] dark:hover:text-slate-200"
                aria-label="关闭"
                @click="handleCancel"
              >
                <PhX class="h-4 w-4" />
              </button>
            </div>

            <textarea
              v-model="draft"
              :placeholder="placeholder"
              rows="4"
              class="w-full resize-none rounded-2xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-300/70 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:ring-[#2a303c]"
            />

            <div v-if="error" class="mt-2 text-xs text-rose-600">{{ error }}</div>

            <div class="mt-4 flex gap-3">
              <button
                type="button"
                @click="handleCancel"
                class="flex-1 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-200 dark:hover:bg-[#1a1f29]"
              >
                {{ cancelText }}
              </button>
              <button
                type="button"
                @click="handleConfirm"
                :disabled="confirmDisabled"
                class="flex-1 rounded-xl bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50 dark:bg-slate-200 dark:text-slate-900 dark:hover:bg-white"
              >
                {{ confirmText }}
              </button>
            </div>
          </div>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { PhX } from "@phosphor-icons/vue";

interface Props {
  visible: boolean;
  title: string;
  description?: string;
  placeholder?: string;
  confirmText?: string;
  cancelText?: string;
  minLength?: number;
}

const props = withDefaults(defineProps<Props>(), {
  description: "",
  placeholder: "",
  confirmText: "确认",
  cancelText: "取消",
  minLength: 1,
});

const emit = defineEmits<{
  confirm: [text: string];
  cancel: [];
  "update:visible": [value: boolean];
}>();

const draft = ref("");
const error = ref("");

const confirmDisabled = computed(() => {
  const min = props.minLength ?? 1;
  return draft.value.trim().length < min;
});

function handleConfirm() {
  error.value = "";
  const value = draft.value.trim();
  if (value.length < (props.minLength ?? 1)) {
    error.value = "请填写内容";
    return;
  }
  emit("confirm", value);
  emit("update:visible", false);
}

function handleCancel() {
  emit("cancel");
  emit("update:visible", false);
}

watch(
  () => props.visible,
  (open) => {
    if (open) {
      draft.value = "";
      error.value = "";
      document.body.style.overflow = "hidden";
    } else {
      document.body.style.overflow = "";
    }
  }
);
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
.scale-enter-active,
.scale-leave-active {
  transition: all 0.2s ease;
}
.scale-enter-from,
.scale-leave-to {
  opacity: 0;
  transform: scale(0.96);
}
</style>

