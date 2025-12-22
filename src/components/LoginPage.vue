<template>
  <div
    class="relative flex min-h-screen w-full items-center justify-center overflow-hidden bg-[#fde8f1] px-6 py-10 text-slate-900"
    style="background-image: radial-gradient(circle, rgba(239, 68, 68, 0.25) 1px, transparent 1px); background-size: 18px 18px;"
  >
    <div class="pointer-events-none absolute left-8 top-8 hidden sm:block">
      <div class="floating-sticker -rotate-6 bg-yellow-300 px-4 py-2 text-sm font-bold text-slate-900">
        <PhHandWaving :size="16" class="mr-1 inline-block" />
        HEY!
      </div>
    </div>
    <div class="pointer-events-none absolute bottom-10 right-10 hidden sm:block">
      <div class="floating-bubble flex h-12 w-12 items-center justify-center rounded-full border-2 border-slate-900 bg-emerald-400 text-slate-900">
        <PhChatCircleDots weight="fill" :size="22" />
      </div>
    </div>
    <div class="relative w-full max-w-md rounded-2xl border-2 border-slate-900 bg-white px-8 py-8 shadow-[10px_10px_0_rgba(15,23,42,0.1)]">
      <div class="mb-6">
        <div class="mb-2 inline-flex items-center rounded border border-slate-900 bg-slate-900 px-2 py-0.5 text-[10px] font-semibold text-white">
          BETA ACCESS
        </div>
        <h1 class="mb-1 text-2xl font-extrabold tracking-tight text-slate-900">星云聊天室</h1>
        <p class="text-xs text-slate-500">别急着离开，先来打个招呼。</p>
      </div>

      <div class="mb-4 flex gap-2 text-xs font-semibold">
        <button
          type="button"
          @click="setMode('login')"
          :class="mode === 'login' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600'"
          class="rounded border-2 border-slate-900 px-3 py-1"
        >
          登录
        </button>
        <button
          type="button"
          @click="setMode('register')"
          :class="mode === 'register' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600'"
          class="rounded border-2 border-slate-900 px-3 py-1"
        >
          注册
        </button>
        <button
          type="button"
          @click="setMode('reset')"
          :class="mode === 'reset' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600'"
          class="rounded border-2 border-slate-900 px-3 py-1"
        >
          申诉
        </button>
      </div>

      <form @submit.prevent="handleSubmit" class="space-y-4">
        <div v-if="mode === 'register'">
          <label class="mb-1.5 block text-xs font-semibold text-slate-700">昵称</label>
          <input
            v-model="name"
            type="text"
            required
            placeholder="你的名字"
            class="w-full rounded border-2 border-slate-900 bg-white px-4 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
          />
        </div>

        <div>
          <label class="mb-1.5 block text-xs font-semibold text-slate-700">邮箱</label>
          <input
            v-model="email"
            type="email"
            required
            placeholder="alex@example.com"
            class="w-full rounded border-2 border-slate-900 bg-white px-4 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
          />
          <p class="mt-1 text-[11px] text-slate-400">
            {{ mode === 'reset' ? '管理员将根据邮箱核验并手动重置' : '将用于登录和找回密码' }}
          </p>
        </div>

        <div v-if="mode !== 'reset'">
          <div class="mb-1.5 flex items-center justify-between">
            <label class="text-xs font-semibold text-slate-700">安全密钥</label>
            <button
              v-if="mode === 'login'"
              type="button"
              class="text-[10px] font-semibold text-slate-500 hover:text-slate-700"
              @click="setMode('reset')"
            >
              忘记密码
            </button>
          </div>
          <div class="flex items-center rounded border-2 border-slate-900 bg-white px-3">
            <input
              v-model="password"
              :type="showPassword ? 'text' : 'password'"
              required
              placeholder="••••••"
              class="w-full bg-transparent py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
            />
            <button
              type="button"
              class="ml-2 inline-flex items-center text-slate-500 hover:text-slate-700"
              @click="showPassword = !showPassword"
              :aria-label="showPassword ? '隐藏密码' : '显示密码'"
            >
              <PhEye v-if="!showPassword" :size="18" />
              <PhEyeSlash v-else :size="18" />
            </button>
          </div>
          <div v-if="mode === 'login'" class="mt-2 flex items-center justify-between text-[11px] text-slate-500">
            <label class="flex items-center gap-2">
              <input v-model="rememberMe" type="checkbox" class="h-3.5 w-3.5 accent-slate-900" />
              记住我
            </label>
            <span>键盘 Enter 可直接登录</span>
          </div>
        </div>

        <div v-if="mode === 'register'">
          <label class="mb-1.5 block text-xs font-semibold text-slate-700">
            确认密码
          </label>
          <input
            v-model="confirmPassword"
            :type="showPassword ? 'text' : 'password'"
            required
            placeholder="••••••"
            class="w-full rounded border-2 border-slate-900 bg-white px-4 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
          />
        </div>

        <div v-if="mode === 'reset'">
          <label class="mb-1.5 block text-xs font-semibold text-slate-700">申诉说明（可选）</label>
          <textarea
            v-model="appealReason"
            rows="3"
            placeholder="例如：无法登录、原手机号不可用等"
            class="w-full rounded border-2 border-slate-900 bg-white px-4 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
          ></textarea>
          <p class="mt-2 text-[11px] text-slate-500">提交后管理员会手动重置密码并线下通知</p>
        </div>

        <div v-if="error" class="rounded border-2 border-red-500 bg-red-50 p-3 text-xs text-red-600">
          {{ error }}
        </div>
        <div v-if="statusMessage" class="rounded border-2 border-slate-900 bg-slate-50 p-3 text-xs text-slate-600">
          {{ statusMessage }}
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full rounded bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white shadow-[4px_4px_0_rgba(15,23,42,0.2)] transition hover:translate-x-0.5 hover:translate-y-0.5 disabled:opacity-50"
        >
          {{ primaryLabel }}
        </button>
      </form>

      <div class="my-6 border-t-2 border-dashed border-slate-200"></div>

      <div class="border-t border-slate-100 pt-4">
        <div class="text-center text-xs text-slate-500">
          {{ mode === 'login' ? '新人？' : '已有账号？' }}
          <button
            type="button"
            class="mx-1 inline-flex items-center rounded border border-slate-900 px-1.5 py-0.5 text-[10px] text-slate-700"
            @click="setMode(mode === 'login' ? 'register' : 'login')"
          >
            {{ mode === 'login' ? '去注册' : '去登录' }}
          </button>
        </div>
        <div class="mt-3 text-center text-[10px] text-slate-400">
          继续操作即表示同意 <span class="underline decoration-dotted">用户协议</span> 与 <span class="underline decoration-dotted">隐私政策</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.floating-sticker {
  border: 2px solid #0f172a;
  border-radius: 8px;
  box-shadow: 6px 6px 0 rgba(15, 23, 42, 0.15);
  animation: float-up 6s ease-in-out infinite;
}

.floating-bubble {
  box-shadow: 6px 6px 0 rgba(15, 23, 42, 0.15);
  animation: float-down 7s ease-in-out infinite;
}

@keyframes float-up {
  0% {
    transform: translateY(0) rotate(-6deg);
  }
  50% {
    transform: translateY(-10px) rotate(-4deg);
  }
  100% {
    transform: translateY(0) rotate(-6deg);
  }
}

@keyframes float-down {
  0% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(10px);
  }
  100% {
    transform: translateY(0);
  }
}
</style>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { PhChatCircleDots, PhEye, PhEyeSlash, PhHandWaving } from "@phosphor-icons/vue";
import { login, register, requestPasswordResetAppeal } from "../api/auth";

const emit = defineEmits<{
  loginSuccess: [];
}>();

const mode = ref<"login" | "register" | "reset">("login");
const name = ref("");
const email = ref("");
const password = ref("");
const confirmPassword = ref("");
const loading = ref(false);
const error = ref("");
const statusMessage = ref("");
const showPassword = ref(false);
const rememberMe = ref(false);
const appealReason = ref("");

  const primaryLabel = computed(() => {
    if (loading.value) return "处理中...";
    if (mode.value === "register") return "创建账号 →";
    if (mode.value === "reset") return "提交申诉 →";
    return "即刻连接 →";
  });

const setMode = (next: "login" | "register" | "reset", keepStatus = false) => {
  mode.value = next;
  error.value = "";
  if (!keepStatus) statusMessage.value = "";
  confirmPassword.value = "";
  appealReason.value = "";
};

onMounted(() => {
  const remembered = localStorage.getItem("rememberMe") === "true";
  rememberMe.value = remembered;
  if (remembered) {
    const savedEmail = localStorage.getItem("rememberEmail");
    const savedPassword = localStorage.getItem("rememberPassword");
    if (savedEmail) email.value = savedEmail;
    if (savedPassword) password.value = savedPassword;
  }
});

const handleLogin = async () => {
  error.value = "";
  statusMessage.value = "";
  loading.value = true;

  try {
    const response = await login({
      email: email.value,
      password: password.value,
    });

    // 保存 token
    localStorage.setItem("token", response.token);
    localStorage.setItem("user", JSON.stringify(response.user));
    if (rememberMe.value) {
      localStorage.setItem("rememberMe", "true");
      localStorage.setItem("rememberEmail", email.value);
      localStorage.setItem("rememberPassword", password.value);
    } else {
      localStorage.removeItem("rememberMe");
      localStorage.removeItem("rememberEmail");
      localStorage.removeItem("rememberPassword");
    }

    emit("loginSuccess");
  } catch (err) {
    error.value = err instanceof Error ? err.message : "登录失败，请重试";
  } finally {
    loading.value = false;
  }
};

const handleRegister = async () => {
  if (password.value.length < 6) {
    error.value = "密码至少 6 位";
    return;
  }
  if (password.value !== confirmPassword.value) {
    error.value = "两次输入的密码不一致";
    return;
  }
  error.value = "";
  statusMessage.value = "";
  loading.value = true;

  try {
    const response = await register({
      name: name.value,
      email: email.value,
      password: password.value,
    });
    localStorage.setItem("token", response.token);
    localStorage.setItem("user", JSON.stringify(response.user));
    emit("loginSuccess");
  } catch (err) {
    error.value = err instanceof Error ? err.message : "注册失败，请重试";
  } finally {
    loading.value = false;
  }
};

const handleAppeal = async () => {
  if (!email.value) {
    error.value = "请先填写邮箱";
    return;
  }
  error.value = "";
  statusMessage.value = "";
  loading.value = true;
  try {
    const response = await requestPasswordResetAppeal(email.value, appealReason.value);
    statusMessage.value = response.message || "申诉已提交，请等待管理员处理";
    setMode("login", true);
  } catch (err) {
    error.value = err instanceof Error ? err.message : "提交失败，请重试";
  } finally {
    loading.value = false;
  }
};

const handleSubmit = async () => {
  if (mode.value === "register") {
    await handleRegister();
    return;
  }
  if (mode.value === "reset") {
    await handleAppeal();
    return;
  }
  await handleLogin();
};
</script>
