import { ref, watch, onMounted } from "vue";

// 全局状态，确保所有组件共享
const isDark = ref(false);

// 从 localStorage 读取保存的主题
const loadTheme = () => {
  if (typeof window === "undefined") return;
  const saved = localStorage.getItem("darkMode");
  if (saved !== null) {
    // 有保存的主题，使用保存的值
    isDark.value = saved === "true";
  } else {
    // 没有保存的主题，跟随系统偏好
    isDark.value = window.matchMedia("(prefers-color-scheme: dark)").matches;
  }
  applyTheme();
};

// 应用主题到 DOM
const applyTheme = () => {
  if (typeof document === "undefined") return;
  if (isDark.value) {
    document.documentElement.classList.add("dark");
  } else {
    document.documentElement.classList.remove("dark");
  }
};

// 初始化（只在客户端执行）
if (typeof window !== "undefined") {
  loadTheme();
  
  // 监听系统主题变化
  const mediaQuery = window.matchMedia("(prefers-color-scheme: dark)");
  mediaQuery.addEventListener("change", (e) => {
    if (!localStorage.getItem("darkMode")) {
      isDark.value = e.matches;
      applyTheme();
    }
  });
}

export function useDarkMode() {
  // 切换主题
  const toggleDarkMode = () => {
    isDark.value = !isDark.value;
    localStorage.setItem("darkMode", String(isDark.value));
    applyTheme();
  };

  return {
    isDark,
    toggleDarkMode,
  };
}

