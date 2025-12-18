<template>
  <div class="flex min-h-screen items-center justify-center bg-gradient-to-br from-emerald-50 to-white dark:from-slate-900 dark:to-slate-800 p-4">
    <div class="w-full max-w-md rounded-2xl bg-white dark:bg-slate-800 p-8 shadow-lg">
      <div class="mb-8 text-center">
        <h1 class="mb-2 text-3xl font-bold text-slate-900 dark:text-slate-100">产品聊天室</h1>
        <p class="text-sm text-slate-500 dark:text-slate-400">请登录以继续</p>
      </div>

      <form @submit.prevent="handleLogin" class="space-y-4">
        <div>
          <label class="mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300">
            邮箱
          </label>
          <input
            v-model="email"
            type="email"
            required
            placeholder="alex@example.com"
            class="w-full rounded-lg border border-slate-200 dark:border-slate-600 px-4 py-2.5 text-sm !text-gray-900 dark:!text-slate-100 placeholder:text-slate-400 dark:placeholder:text-slate-500 bg-white dark:bg-slate-700 focus:border-emerald-400 dark:focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-400/20 dark:focus:ring-emerald-500/20"
            style="color: #000000 !important;"
          />
        </div>

        <div>
          <label class="mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300">
            密码
          </label>
          <input
            v-model="password"
            type="password"
            required
            placeholder="••••••"
            class="w-full rounded-lg border border-slate-200 dark:border-slate-600 px-4 py-2.5 text-sm !text-gray-900 dark:!text-slate-100 placeholder:text-slate-400 dark:placeholder:text-slate-500 bg-white dark:bg-slate-700 focus:border-emerald-400 dark:focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-400/20 dark:focus:ring-emerald-500/20"
            style="color: #000000 !important;"
          />
        </div>

        <div v-if="error" class="rounded-lg bg-red-50 p-3 text-sm text-red-600">
          {{ error }}
        </div>

        <button
          type="submit"
          :disabled="loading"
          class="w-full rounded-lg bg-emerald-500 px-4 py-2.5 text-sm font-medium text-white hover:bg-emerald-600 disabled:opacity-50"
        >
          {{ loading ? "登录中..." : "登录" }}
        </button>
      </form>

      <div class="mt-6 border-t border-slate-200 pt-6">
        <p class="mb-3 text-xs text-slate-500 dark:text-slate-400">测试账号：</p>
        <div class="space-y-2 text-xs">
          <div
            v-for="account in testAccounts"
            :key="account.email"
            class="flex items-center justify-between rounded-lg bg-slate-50 dark:bg-slate-700/50 p-2"
          >
            <div>
              <div class="font-medium text-slate-700 dark:text-slate-200">{{ account.name }}</div>
              <div class="text-slate-500 dark:text-slate-400">{{ account.email }}</div>
            </div>
            <button
              @click="fillAccount(account)"
              class="rounded px-2 py-1 text-emerald-600 hover:bg-emerald-50 dark:text-emerald-400 dark:hover:bg-emerald-900/30"
            >
              使用
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { login } from "../api/auth";

const emit = defineEmits<{
  loginSuccess: [];
}>();

const email = ref("");
const password = ref("");
const loading = ref(false);
const error = ref("");

const testAccounts = [
  { name: "Alex Chen", email: "alex@example.com", password: "123456" },
  { name: "Mia Zhao", email: "mia@example.com", password: "123456" },
  { name: "Leo Wang", email: "leo@example.com", password: "123456" },
  { name: "Sophia Li", email: "sophia@example.com", password: "123456" },
];

const fillAccount = (account: typeof testAccounts[0]) => {
  email.value = account.email;
  password.value = account.password;
};

const handleLogin = async () => {
  error.value = "";
  loading.value = true;

  try {
    const response = await login({
      email: email.value,
      password: password.value,
    });

    // 保存 token
    localStorage.setItem("token", response.token);
    localStorage.setItem("user", JSON.stringify(response.user));

    emit("loginSuccess");
  } catch (err) {
    error.value = err instanceof Error ? err.message : "登录失败，请重试";
  } finally {
    loading.value = false;
  }
};
</script>

