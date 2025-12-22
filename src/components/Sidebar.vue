<template>
  <aside
    class="panel-shell flex h-full w-[260px] flex-col border-r border-[#e3efd4] bg-[#f7fbf3]"
    :class="wrapperClass"
  >
    <!-- 顶部：当前登录用户的小卡片（头像 + 名称 + 在线状态） -->
    <div class="flex items-center gap-3 px-4 py-4 border-b border-[#e3efd4]">
      <img
        :src="getUserAvatarSrc(me, 72)"
        :alt="me.name"
        class="h-9 w-9 rounded-full ring-2 ring-emerald-300/70 ring-offset-2 ring-offset-[#f7fbf3] object-cover"
      />
      <div class="flex flex-1 flex-col min-w-0">
        <div class="flex items-center gap-2">
          <span class="text-sm font-semibold truncate text-slate-900">{{ me.name }}</span>
          <span
            class="h-2 w-2 rounded-full bg-emerald-400 shadow-[0_0_0_3px_rgba(74,222,128,0.45)]"
          />
          <button
            type="button"
            class="ml-auto inline-flex h-7 w-7 items-center justify-center rounded-md text-slate-500 hover:bg-emerald-50 hover:text-emerald-700 dark:text-slate-300 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50"
            title="换一个头像"
            @click="shuffleAvatar"
          >
            <PhArrowsClockwise class="h-4 w-4" />
          </button>
        </div>
        <span class="text-xs text-slate-500 truncate">
          {{ me.title ?? "在线" }}
        </span>
      </div>
    </div>

    <!-- 中部：频道列表区域（文本频道 + 私信） -->
    <div class="thin-scrollbar flex-1 overflow-y-auto">
      <div class="px-3 py-3 space-y-4">
        <!-- 公共频道分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-emerald-700 dark:text-slate-300">
              公共频道
            </div>
            <button
              v-if="props.isAdmin"
              type="button"
              class="rounded-md px-2 py-1 text-[11px] text-emerald-700 hover:bg-emerald-50 hover:text-emerald-800 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50"
              @click="emit('open-create-public')"
            >
              + 新建
            </button>
          </div>
          <div class="space-y-1">
            <button
              v-for="channel in publicChannels"
              :key="channel.id"
              class="group flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-[12px] leading-5 transition md:text-[13px]"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm ring-1 ring-emerald-200 dark:bg-[#12151c] dark:text-slate-50 dark:ring-[#2a303c]'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50'
              "
              @click="selectChannel(channel.id)"
            >
              <PhHash class="h-4 w-4 text-emerald-500" />
              <span class="flex-1 truncate">
                # {{ channel.name }}
              </span>
              <span
                v-if="channel.unreadCount"
                class="ml-auto mr-8 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <span
                v-if="channel.isMuted"
                class="ml-1 text-slate-400"
                aria-label="已静音"
              >
                <PhBellSlash class="h-3 w-3" />
              </span>
            </button>
          </div>
        </div>

        <!-- 私密房间分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-emerald-700 dark:text-slate-300">
              私密房间
            </div>
            <div class="flex items-center gap-1">
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded-md px-2 py-1 text-[11px] font-medium text-emerald-700 hover:bg-emerald-50 hover:text-emerald-800 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50"
                @click="showJoinDialog = true"
                title="使用邀请码加入私密房间"
              >
                <PhLink class="h-3.5 w-3.5 opacity-80" />
                加入
              </button>
              <button
                type="button"
                class="rounded-md px-2 py-1 text-[11px] font-medium text-emerald-700 hover:bg-emerald-50 hover:text-emerald-800 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50"
                @click="emit('open-create-private')"
              >
                + 新建
              </button>
            </div>
          </div>
          <div v-if="deleteError" class="px-2 pt-1 text-[11px] text-rose-600">
            {{ deleteError }}
          </div>
          <div class="space-y-1">
            <div
              v-for="channel in privateRooms"
              :key="channel.id"
              class="group relative flex w-full items-center gap-2 rounded-md px-2 py-1.5 pr-10 text-left text-[12px] leading-5 transition md:text-[13px]"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm ring-1 ring-emerald-200 dark:bg-[#12151c] dark:text-slate-50 dark:ring-[#2a303c]'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50'
              "
            >
              <button class="flex min-w-0 flex-1 items-center gap-2 pr-8 text-left" @click="selectChannel(channel.id)">
                <PhChatCircle class="h-4 w-4 shrink-0 text-emerald-500" />
                <span class="truncate">
                  {{ channel.name }}
                </span>
              </button>
              <span
                v-if="channel.unreadCount"
                class="absolute right-10 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <button
                v-if="canDeletePrivateRoom(channel)"
                type="button"
                class="absolute right-1 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-rose-50 hover:text-rose-600 dark:text-slate-500 dark:hover:bg-rose-500/10 dark:hover:text-rose-300 group-hover:opacity-100"
                title="删除私密房间"
                aria-label="删除私密房间"
                @click.stop="openDeleteDialog(channel)"
              >
                <PhTrash class="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        <div class="h-px bg-emerald-100" />

        <!-- 私信分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-emerald-700">
              私信
            </div>
            <button
              type="button"
              class="rounded-md px-2 py-1 text-[11px] text-emerald-700 hover:bg-emerald-50 hover:text-emerald-800 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50"
              @click="emit('open-create-dm')"
            >
              + 新建
            </button>
          </div>
          <div class="space-y-1">
            <div
              v-for="channel in dmChannels"
              :key="channel.id"
              class="group relative flex w-full items-center gap-2 rounded-md px-2 py-1.5 pr-16 text-left text-[12px] leading-5 transition md:text-[13px]"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm ring-1 ring-emerald-200 dark:bg-[#12151c] dark:text-slate-50 dark:ring-[#2a303c]'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-200 dark:hover:bg-[#1a1f29] dark:hover:text-slate-50'
              "
            >
              <button class="flex min-w-0 flex-1 items-center gap-2 pr-8 text-left" @click="selectChannel(channel.id)">
                <PhUser class="h-4 w-4 shrink-0 text-emerald-500" />
                <span class="truncate">
                  {{ channel.name }}
                </span>
              </button>
              <span
                v-if="channel.unreadCount"
                class="absolute right-16 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <button
                type="button"
                class="absolute right-1 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-slate-100 hover:text-slate-700 dark:text-slate-500 dark:hover:bg-[#1a1f29] dark:hover:text-slate-200 group-hover:opacity-100"
                title="清空对话（仅自己）"
                aria-label="清空对话"
                @click.stop="openClearDmDialog(channel)"
              >
                <PhEraser class="h-4 w-4" />
              </button>
              <button
                type="button"
                class="absolute right-8 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-rose-50 hover:text-rose-600 dark:text-slate-500 dark:hover:bg-rose-500/10 dark:hover:text-rose-300 group-hover:opacity-100"
                title="删除对话框（仅自己）"
                aria-label="删除对话框"
                @click.stop="openHideDmDialog(channel)"
              >
                <PhTrash class="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部：快捷操作 -->
    <div class="px-3 py-3">
      <div class="flex items-center justify-between">
        <!-- 主题切换：单按钮、无文字 -->
        <button
          type="button"
          @click="toggleDarkMode"
          class="group flex h-10 w-10 items-center justify-center rounded-2xl border border-emerald-200 bg-white text-emerald-700 shadow-sm transition hover:bg-emerald-50 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-200 dark:hover:bg-[#1a1f29]"
          :aria-label="isDark ? '切换到浅色主题' : '切换到深色主题'"
          :title="isDark ? '浅色主题' : '深色主题'"
        >
          <PhSun v-if="isDark" class="h-5 w-5" />
          <PhMoon v-else class="h-5 w-5" />
        </button>

        <!-- 退出登录：弱化为图标按钮（hover 才明显） -->
        <button
          type="button"
          @click="handleLogout"
          class="group flex h-10 w-10 items-center justify-center rounded-2xl border border-transparent bg-transparent text-slate-400 transition hover:border-slate-200 hover:bg-slate-50 hover:text-slate-600 dark:text-slate-500 dark:hover:border-[#232832] dark:hover:bg-[#1a1f29] dark:hover:text-slate-200"
          aria-label="退出登录"
          title="退出登录"
        >
          <PhSignOut class="h-5 w-5" />
        </button>
      </div>
    </div>

    <!-- 退出登录确认对话框 -->
    <ConfirmDialog
      v-model:visible="showLogoutDialog"
      title="退出登录"
      message="确定要退出登录吗？退出后需要重新登录才能使用。"
      confirm-text="退出"
      cancel-text="取消"
      @confirm="handleLogoutConfirm"
    />

    <!-- 使用邀请码加入弹窗 -->
    <JoinByInviteDialog
      :visible="showJoinDialog"
      @close="showJoinDialog = false"
      @joined="handleJoinedByInvite"
    />

    <ConfirmDialog
      v-model:visible="showDeleteDialog"
      title="删除私密房间"
      :message="deleteTarget ? `确定删除“${deleteTarget.name}”吗？删除后不可恢复。` : '确定删除该私密房间吗？删除后不可恢复。'"
      confirm-text="删除"
      cancel-text="取消"
      @confirm="confirmDelete"
    />

    <ConfirmDialog
      v-model:visible="showClearDmDialog"
      title="清空私信对话"
      :message="clearDmTarget ? `清空与“${clearDmTarget.name}”的对话？只会影响你自己，对方不受影响。` : '清空该私信对话？只会影响你自己，对方不受影响。'"
      confirm-text="清空"
      cancel-text="取消"
      @confirm="confirmClearDm"
    />

    <ConfirmDialog
      v-model:visible="showHideDmDialog"
      title="删除私信对话框"
      :message="hideDmTarget ? `删除与“${hideDmTarget.name}”的对话框？只会影响你自己，对方不受影响。` : '删除该私信对话框？只会影响你自己，对方不受影响。'"
      confirm-text="删除"
      cancel-text="取消"
      @confirm="confirmHideDm"
    />
  </aside>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import {
  PhBellSlash,
  PhArrowsClockwise,
  PhChatCircle,
  PhEraser,
  PhHash,
  PhLink,
  PhMoon,
  PhSignOut,
  PhSun,
  PhTrash,
  PhUser,
} from "@phosphor-icons/vue";
import type { Channel } from "../types";
import { clearDmConversation, deletePrivateRoom, hideDmConversation, updateMyAvatarSeed } from "../api";
import ConfirmDialog from "./ConfirmDialog.vue";
import JoinByInviteDialog from "./JoinByInviteDialog.vue";
import { useToast } from "../composables/useToast";
import { useDarkMode } from "../composables/useDarkMode";
import { getUserAvatarSrc } from "../utils/avatar";

interface Props {
  activeChannelId: string;
  channels: Channel[];
  isAdmin?: boolean;
  wrapperClass?: string;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  "update:activeChannelId": [id: string];
  "open-create-public": [];
  "open-create-private": [];
  "open-create-dm": [];
  "channel-deleted": [channelId: string];
  "channel-joined": [channelId: string];
  "dm-cleared": [channelId: string];
  "dm-hidden": [channelId: string];
  logout: [];
}>();

// 从 localStorage 获取当前用户信息
const me = computed(() => {
  const userStr = localStorage.getItem("user");
  if (userStr) {
    try {
      const user = JSON.parse(userStr);
      return {
        id: user.id,
        name: user.name || "Unknown",
        title: user.title || "在线",
        avatarSeed: user.avatarSeed,
        avatarUrl: user.avatarUrl,
      };
    } catch {
      return {
        name: "Unknown",
        title: "在线",
      };
    }
  }
  return {
    name: "Unknown",
    title: "在线",
  };
});

const publicChannels = computed(() => props.channels.filter((c) => c.category === "Public Channels"));
const privateRooms = computed(() => props.channels.filter((c) => c.category === "Private Rooms"));
const dmChannels = computed(() =>
  props.channels.filter((c) => c.category === "Direct Messages" && !c.isHidden)
);

const selectChannel = (id: string) => {
  emit("update:activeChannelId", id);
};

const initials = (name: string) =>
  name
    .split(" ")
    .map((n) => n[0])
    .join("");

async function shuffleAvatar() {
  try {
    const res = await updateMyAvatarSeed();
    const raw = localStorage.getItem("user");
    const existing = raw ? (JSON.parse(raw) as any) : {};
    existing.avatarSeed = res.avatarSeed;
    localStorage.setItem("user", JSON.stringify(existing));
  } catch (error) {
    toast.error("更新头像失败", error instanceof Error ? error.message : String(error));
  }
}

const showLogoutDialog = ref(false);
const showJoinDialog = ref(false);
const showDeleteDialog = ref(false);
const deleteTarget = ref<Channel | null>(null);
const deleteError = ref<string>("");
const deletingChannelId = ref<string | null>(null);
const showClearDmDialog = ref(false);
const clearDmTarget = ref<Channel | null>(null);
const clearingDmId = ref<string | null>(null);
const showHideDmDialog = ref(false);
const hideDmTarget = ref<Channel | null>(null);
const hidingDmId = ref<string | null>(null);
const toast = useToast();
const { isDark, toggleDarkMode } = useDarkMode();

const handleJoinedByInvite = (channelId: string) => {
  showJoinDialog.value = false;
  emit("channel-joined", channelId);
};

function canDeletePrivateRoom(channel: Channel): boolean {
  return channel.type === "text" && channel.visibility === "PRIVATE" && channel.myRole === "OWNER";
}

function openDeleteDialog(channel: Channel) {
  if (deletingChannelId.value) return;
  deleteError.value = "";
  deleteTarget.value = channel;
  showDeleteDialog.value = true;
}

async function confirmDelete() {
  const target = deleteTarget.value;
  if (!target) return;
  if (deletingChannelId.value) return;

  const channelId = Number(target.id);
  if (!Number.isFinite(channelId)) return;

  deletingChannelId.value = target.id;
  try {
    await deletePrivateRoom(channelId);
    emit("channel-deleted", target.id);
  } catch (e) {
    deleteError.value = e instanceof Error ? e.message : String(e);
    console.error("Failed to delete private room:", e);
  } finally {
    deletingChannelId.value = null;
    deleteTarget.value = null;
  }
}

function openClearDmDialog(channel: Channel) {
  if (clearingDmId.value) return;
  clearDmTarget.value = channel;
  showClearDmDialog.value = true;
}

async function confirmClearDm() {
  const target = clearDmTarget.value;
  if (!target) return;
  if (clearingDmId.value) return;
  const channelId = Number(target.id);
  if (!Number.isFinite(channelId)) return;

  clearingDmId.value = target.id;
  try {
    await clearDmConversation(channelId);
    toast.success("已清空对话");
    emit("dm-cleared", target.id);
  } catch (e) {
    toast.error("清空失败", e instanceof Error ? e.message : String(e));
  } finally {
    clearingDmId.value = null;
    clearDmTarget.value = null;
  }
}

function openHideDmDialog(channel: Channel) {
  if (hidingDmId.value) return;
  hideDmTarget.value = channel;
  showHideDmDialog.value = true;
}

async function confirmHideDm() {
  const target = hideDmTarget.value;
  if (!target) return;
  if (hidingDmId.value) return;
  const channelId = Number(target.id);
  if (!Number.isFinite(channelId)) return;

  hidingDmId.value = target.id;
  try {
    await hideDmConversation(channelId);
    toast.success("已删除对话框");
    emit("dm-hidden", target.id);
  } catch (e) {
    toast.error("删除失败", e instanceof Error ? e.message : String(e));
  } finally {
    hidingDmId.value = null;
    hideDmTarget.value = null;
  }
}

const handleLogout = () => {
  showLogoutDialog.value = true;
};

const handleLogoutConfirm = () => {
  emit("logout");
};

const wrapperClass = computed(() => props.wrapperClass);
</script>
