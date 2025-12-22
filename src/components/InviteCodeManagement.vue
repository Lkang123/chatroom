<template>
  <div class="space-y-4">
    <ConfirmDialog
      v-model:visible="showRevokeConfirm"
      title="撤销邀请码"
      :message="inviteToRevoke ? `确认撤销邀请码 ${inviteToRevoke.code}？` : '确认撤销该邀请码？'"
      confirm-text="撤销"
      cancel-text="取消"
      @confirm="confirmRevoke"
    />

    <!-- 创建邀请码按钮 -->
    <div class="flex items-center justify-between">
      <h3 class="whitespace-nowrap text-sm font-semibold text-slate-900 dark:text-slate-100">邀请码管理</h3>
      <div class="flex items-center gap-2 whitespace-nowrap">
        <select
          v-model.number="expiresInDays"
          class="h-8 w-[88px] rounded-lg border border-slate-200 bg-white px-2 text-xs text-slate-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200"
          aria-label="邀请码有效期"
        >
          <option :value="1">1 天</option>
          <option :value="7">7 天</option>
          <option :value="30">30 天</option>
        </select>
        <button
          @click="handleCreate"
          :disabled="creating"
          class="h-8 rounded-lg bg-emerald-500 px-3 text-xs font-medium text-white hover:bg-emerald-600 disabled:opacity-50"
        >
          {{ creating ? "处理中..." : activeInvite ? "重置邀请码" : "生成邀请码" }}
        </button>
      </div>
    </div>

    <!-- 邀请码列表 -->
    <div v-if="loading" class="text-xs text-slate-500 dark:text-slate-400">加载中...</div>
    <div v-else-if="!activeInvite" class="rounded-lg bg-slate-50 p-3 text-xs text-slate-500 dark:bg-slate-800 dark:text-slate-400">
      暂无邀请码
    </div>
    <div v-else class="space-y-2">
      <div
        class="flex items-center justify-between rounded-lg border border-slate-200 bg-white p-3 dark:border-slate-700 dark:bg-slate-800"
      >
        <div class="flex-1">
          <div class="flex items-center gap-2">
            <code class="rounded bg-slate-100 px-2 py-1 text-sm font-mono font-semibold text-slate-900 dark:bg-slate-900 dark:text-slate-100">
              {{ activeInvite.code }}
            </code>
            <button
              @click="copyCode(activeInvite.code)"
              class="text-xs text-emerald-600 hover:text-emerald-700 dark:text-emerald-400"
            >
              复制
            </button>
          </div>
          <div class="mt-1 text-xs text-slate-500 dark:text-slate-400">
            由 {{ activeInvite.createdByUserName }} 创建于 {{ formatDate(activeInvite.createdAt) }}
            <span v-if="activeInvite.expiresAt"> · 有效期至 {{ formatDate(activeInvite.expiresAt) }}</span>
            <span v-else> · 长期有效</span>
            · 已使用 {{ activeInvite.usageCount }} 次
            <button
              v-if="activeInvite.usageCount > 0"
              @click="viewUsages(activeInvite)"
              class="ml-1 text-emerald-600 hover:underline dark:text-emerald-400"
            >
              查看记录
            </button>
          </div>
        </div>
        <button
          @click="handleRevoke(activeInvite)"
          :disabled="revokingId === activeInvite.id"
          class="ml-2 rounded px-2 py-1 text-xs text-rose-600 hover:bg-rose-50 dark:text-rose-400 dark:hover:bg-rose-900/20"
        >
          {{ revokingId === activeInvite.id ? "撤销中..." : "撤销" }}
        </button>
      </div>
    </div>

    <!-- 使用记录弹窗 -->
    <div v-if="showUsages" class="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div class="absolute inset-0 bg-black/60" @click="showUsages = false" />
      <div class="relative w-full max-w-md rounded-2xl bg-white p-5 shadow-xl dark:bg-slate-800">
        <div class="mb-3 flex items-center justify-between">
          <h4 class="text-sm font-semibold text-slate-900 dark:text-slate-100">使用记录</h4>
          <button @click="showUsages = false" class="text-xs text-slate-500 hover:text-slate-700 dark:text-slate-400">
            关闭
          </button>
        </div>
        <div v-if="loadingUsages" class="text-xs text-slate-500 dark:text-slate-400">加载中...</div>
        <div v-else-if="usages.length === 0" class="text-xs text-slate-500 dark:text-slate-400">暂无使用记录</div>
        <div v-else class="max-h-80 space-y-2 overflow-y-auto">
          <div
            v-for="usage in usages"
            :key="`${usage.userId}-${usage.usedAt}`"
            class="flex items-center gap-2 text-xs"
          >
            <img
              :src="getUserAvatarSrc({ id: usage.userId, name: usage.userName, avatarSeed: usage.avatarSeed }, 48)"
              :alt="usage.userName"
              class="h-6 w-6 rounded-full"
            />
            <div class="flex-1">
              <div class="text-slate-900 dark:text-slate-100">{{ usage.userName }}</div>
              <div class="text-slate-500 dark:text-slate-400">{{ formatDate(usage.usedAt) }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from "vue";
import {
  createChannelInvite,
  getChannelInvites,
  revokeChannelInvite,
  getInviteUsages,
  type ApiChannelInvite,
  type ApiInviteUsage,
} from "../api";
import { useToast } from "../composables/useToast";
import ConfirmDialog from "./ConfirmDialog.vue";
import { getUserAvatarSrc } from "../utils/avatar";

interface Props {
  channelId: string;
}

const props = defineProps<Props>();
const toast = useToast();

const invites = ref<ApiChannelInvite[]>([]);
const loading = ref(false);
const creating = ref(false);
const showUsages = ref(false);
const usages = ref<ApiInviteUsage[]>([]);
const loadingUsages = ref(false);
const revokingId = ref<number | null>(null);

const showRevokeConfirm = ref(false);
const inviteToRevoke = ref<ApiChannelInvite | null>(null);
const expiresInDays = ref(7);

const numericChannelId = computed(() => Number(props.channelId));
const hasValidChannelId = computed(
  () => Number.isFinite(numericChannelId.value) && numericChannelId.value > 0
);
const activeInvite = computed(() => invites.value[0] || null);

async function loadInvites() {
  if (!hasValidChannelId.value) {
    invites.value = [];
    return;
  }
  loading.value = true;
  try {
    invites.value = await getChannelInvites(numericChannelId.value);
  } catch (e) {
    toast.error("加载邀请码失败", e instanceof Error ? e.message : String(e));
  } finally {
    loading.value = false;
  }
}

async function handleCreate() {
  if (!hasValidChannelId.value) return;
  creating.value = true;
  try {
    const hadInvite = Boolean(activeInvite.value);
    const invite = await createChannelInvite(numericChannelId.value, expiresInDays.value);
    invites.value = invite ? [invite] : [];
    toast.success(hadInvite ? "邀请码已重置" : "邀请码生成成功", `邀请码：${invite.code}`);
  } catch (e) {
    toast.error("生成邀请码失败", e instanceof Error ? e.message : String(e));
  } finally {
    creating.value = false;
  }
}

async function handleRevoke(invite: ApiChannelInvite) {
  if (revokingId.value != null) return;
  inviteToRevoke.value = invite;
  showRevokeConfirm.value = true;
}

async function confirmRevoke() {
  if (!inviteToRevoke.value) return;
  if (!hasValidChannelId.value) return;
  if (revokingId.value != null) return;

  const invite = inviteToRevoke.value;
  revokingId.value = invite.id;
  try {
    await revokeChannelInvite(numericChannelId.value, invite.id);
    invites.value = invites.value.filter((i) => i.id !== invite.id);
    toast.success("邀请码已撤销");
  } catch (e) {
    toast.error("撤销失败", e instanceof Error ? e.message : String(e));
  } finally {
    revokingId.value = null;
    inviteToRevoke.value = null;
  }
}

async function viewUsages(invite: ApiChannelInvite) {
  showUsages.value = true;
  loadingUsages.value = true;
  try {
    if (!hasValidChannelId.value) return;
    const res = await getInviteUsages(numericChannelId.value, invite.id);
    usages.value = res.items;
  } catch (e) {
    toast.error("加载使用记录失败", e instanceof Error ? e.message : String(e));
  } finally {
    loadingUsages.value = false;
  }
}

function copyCode(code: string) {
  navigator.clipboard.writeText(code).then(
    () => toast.success("复制成功", undefined, 1600),
    () => toast.error("复制失败", undefined, 2200)
  );
}

function formatDate(dateStr: string): string {
  return new Date(dateStr).toLocaleString("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  });
}

watch(
  () => props.channelId,
  () => {
    showUsages.value = false;
    usages.value = [];
    showRevokeConfirm.value = false;
    inviteToRevoke.value = null;
    revokingId.value = null;
    loadInvites();
  },
  { immediate: true }
);
</script>
