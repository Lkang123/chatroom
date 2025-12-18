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
          class="w-full max-w-sm rounded-2xl bg-white dark:bg-slate-800 p-6 shadow-xl"
          @click.stop
        >
          <h3 class="mb-2 text-lg font-semibold text-slate-900 dark:text-slate-100">
            {{ title }}
          </h3>
          <p class="mb-6 text-sm text-slate-600 dark:text-slate-300">
            {{ message }}
          </p>
          <div class="flex gap-3">
            <button
              @click="handleCancel"
              class="flex-1 rounded-lg border border-slate-200 dark:border-slate-600 bg-white dark:bg-slate-700 px-4 py-2.5 text-sm font-medium text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-600"
            >
              {{ cancelText }}
            </button>
            <button
              @click="handleConfirm"
              class="flex-1 rounded-lg bg-emerald-500 dark:bg-emerald-600 px-4 py-2.5 text-sm font-medium text-white hover:bg-emerald-600 dark:hover:bg-emerald-700"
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
import { watch } from "vue";

interface Props {
  visible: boolean;
  title?: string;
  message?: string;
  confirmText?: string;
  cancelText?: string;
}

const props = withDefaults(defineProps<Props>(), {
  title: "确认操作",
  message: "确定要执行此操作吗？",
  confirmText: "确定",
  cancelText: "取消",
});

const emit = defineEmits<{
  confirm: [];
  cancel: [];
  "update:visible": [value: boolean];
}>();

const handleConfirm = () => {
  emit("confirm");
  emit("update:visible", false);
};

const handleCancel = () => {
  emit("cancel");
  emit("update:visible", false);
};

// 监听 visible 变化，防止滚动
watch(
  () => props.visible,
  (newVal) => {
    if (newVal) {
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
  transform: scale(0.95);
}
</style>

