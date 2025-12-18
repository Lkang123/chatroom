<template>
  <div v-if="visible" class="fixed inset-0 z-50 flex items-center justify-center p-4">
    <div class="absolute inset-0 bg-black/60" @click="emit('close')" />
    <div class="relative w-full max-w-md rounded-2xl bg-white p-5 shadow-xl dark:bg-slate-800">
      <div class="mb-4 flex items-center justify-between">
        <h3 class="text-sm font-semibold text-slate-900 dark:text-slate-100">使用邀请码加入</h3>
        <button
          @click="emit('close')"
          class="text-xs text-slate-500 hover:text-slate-700 dark:text-slate-400"
        >
          关闭
        </button>
      </div>

      <form class="space-y-4" @submit.prevent="handleSubmit">
        <div>
          <label class="mb-1 block text-xs font-medium text-slate-600 dark:text-slate-300">
            邀请码
          </label>
          <input
            v-model="code"
            type="text"
            placeholder="输入8位邀请码"
            maxlength="8"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-mono text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/40 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100"
          />
        </div>

        <div class="flex items-center justify-end gap-2">
          <button
            type="button"
            @click="emit('close')"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-700 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-200 dark:hover:bg-slate-700"
          >
            取消
          </button>
          <button
            type="submit"
            :disabled="submitting || code.trim().length !== 8"
            class="rounded-lg bg-emerald-500 px-3 py-2 text-sm font-medium text-white hover:bg-emerald-600 disabled:opacity-50"
          >
            {{ submitting ? "加入中..." : "加入" }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from "vue";
import { joinByInviteCode } from "../api";
import { useToast } from "../composables/useToast";

interface Props {
  visible: boolean;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  close: [];
  joined: [channelId: string];
}>();

const toast = useToast();
const code = ref("");
const submitting = ref(false);

async function handleSubmit() {
  const trimmedCode = code.value.trim();
  if (trimmedCode.length !== 8) return;

  submitting.value = true;
  try {
    const channel = await joinByInviteCode(trimmedCode);
    toast.success("成功加入频道", channel.name);
    emit("joined", String(channel.id));
    code.value = "";
    emit("close");
  } catch (e) {
    toast.error("加入失败", e instanceof Error ? e.message : String(e));
  } finally {
    submitting.value = false;
  }
}

watch(
  () => props.visible,
  (visible) => {
    if (!visible) code.value = "";
  }
);
</script>
