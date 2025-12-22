<template>
  <Teleport to="body">
    <Transition name="fade">
      <div
        v-if="visible"
        class="fixed inset-0 z-50"
        @click.self="handleClose"
      >
        <Transition name="slide">
          <div
            v-if="visible"
            class="absolute w-44 rounded-lg bg-white dark:bg-slate-800 shadow-xl border border-slate-200 dark:border-slate-700 py-1 z-50"
            :style="{ top: `${position.top}px`, left: `${position.left}px` }"
            @click.stop
          >
            <div class="px-1">
              <button
                @click="handleSelectTheme('light')"
                class="w-full flex items-center justify-between gap-2 px-3 py-2 text-sm text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/50 transition-colors rounded"
              >
                <div class="flex items-center gap-2.5">
                  <PhSun class="h-4 w-4 text-slate-500 dark:text-slate-400" />
                  <span>浅色</span>
                </div>
                <PhCheck v-if="!isDark && !isSystem" class="h-4 w-4 text-emerald-600 dark:text-emerald-400" />
              </button>
              
              <button
                @click="handleSelectTheme('dark')"
                class="w-full flex items-center justify-between gap-2 px-3 py-2 text-sm text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/50 transition-colors rounded"
              >
                <div class="flex items-center gap-2.5">
                  <PhMoon class="h-4 w-4 text-slate-500 dark:text-slate-400" />
                  <span>深色</span>
                </div>
                <PhCheck v-if="isDark && !isSystem" class="h-4 w-4 text-emerald-600 dark:text-emerald-400" />
              </button>
              
              <button
                @click="handleSelectTheme('system')"
                class="w-full flex items-center justify-between gap-2 px-3 py-2 text-sm text-slate-700 dark:text-slate-200 hover:bg-slate-50 dark:hover:bg-slate-700/50 transition-colors rounded"
              >
                <div class="flex items-center gap-2.5">
                  <PhMonitor class="h-4 w-4 text-slate-500 dark:text-slate-400" />
                  <span>系统</span>
                </div>
                <PhCheck v-if="isSystem" class="h-4 w-4 text-emerald-600 dark:text-emerald-400" />
              </button>
            </div>
          </div>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from "vue";
import { PhCheck, PhMonitor, PhMoon, PhSun } from "@phosphor-icons/vue";
import { useDarkMode } from "../composables/useDarkMode";

interface Props {
  visible: boolean;
  position: { top: number; left: number };
}

const props = defineProps<Props>();
const emit = defineEmits<{
  close: [];
}>();

const { isDark, toggleDarkMode } = useDarkMode();

// 使用 ref 来追踪系统主题状态，确保响应式更新
const isSystem = ref(localStorage.getItem("darkMode") === null);

// 更新 isSystem 状态
const updateIsSystem = () => {
  isSystem.value = localStorage.getItem("darkMode") === null;
};

const handleClose = () => {
  emit("close");
};

const handleSelectTheme = (theme: "light" | "dark" | "system") => {
  if (theme === "system") {
    // 清除保存的主题，使用系统主题
    localStorage.removeItem("darkMode");
    updateIsSystem();
    const prefersDark = window.matchMedia("(prefers-color-scheme: dark)").matches;
    if (prefersDark !== isDark.value) {
      toggleDarkMode();
    }
  } else {
    // 设置固定主题
    const shouldBeDark = theme === "dark";
    if (shouldBeDark !== isDark.value) {
      toggleDarkMode();
    }
    localStorage.setItem("darkMode", String(shouldBeDark));
    updateIsSystem();
  }
};

// 监听 visible 变化，防止滚动，并在打开时更新状态
watch(
  () => props.visible,
  (newVal) => {
    if (newVal) {
      document.body.style.overflow = "hidden";
      // 打开菜单时更新状态
      updateIsSystem();
    } else {
      document.body.style.overflow = "";
    }
  }
);

// 初始化时更新状态
onMounted(() => {
  updateIsSystem();
});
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

.slide-enter-active,
.slide-leave-active {
  transition: all 0.2s ease;
}

.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(-2px);
}
</style>
