<template>
  <aside
    class="flex h-full w-[260px] flex-col bg-sidebar border-r border-border/70 dark:bg-slate-900 dark:border-slate-700/50"
    :class="wrapperClass"
  >
    <!-- 顶部：当前登录用户的小卡片（头像 + 名称 + 在线状态） -->
    <div class="flex items-center gap-3 px-4 py-3 border-b border-border/60 dark:border-slate-700/50">
      <img
        v-if="me.avatarUrl"
        :src="me.avatarUrl"
        :alt="me.name"
        class="h-9 w-9 rounded-full ring-2 ring-emerald-400/60 ring-offset-2 ring-offset-sidebar object-cover"
      />
      <div
        v-else
        class="h-9 w-9 rounded-full ring-2 ring-emerald-400/60 ring-offset-2 ring-offset-sidebar flex items-center justify-center text-xs font-semibold text-slate-900"
        :style="{ backgroundColor: me.avatarColor }"
      >
        {{ initials(me.name) }}
      </div>
      <div class="flex flex-1 flex-col min-w-0">
        <div class="flex items-center gap-2">
          <span class="text-sm font-medium truncate text-slate-900 dark:text-slate-100">{{ me.name }}</span>
          <span
            class="h-2 w-2 rounded-full bg-emerald-400 shadow-[0_0_0_3px_rgba(16,185,129,0.5)]"
          />
        </div>
        <span class="text-xs text-slate-500 truncate dark:text-slate-400">
          {{ me.title ?? "在线" }}
        </span>
      </div>
      <button
        @click="handleLogout"
        class="flex h-8 w-8 items-center justify-center rounded-md text-slate-500 hover:bg-slate-100 hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-700 dark:hover:text-slate-200"
        aria-label="退出登录"
        title="退出登录"
      >
        <LogOut class="h-4 w-4" />
      </button>
    </div>

    <!-- 中部：频道列表区域（文本频道 + 私信） -->
    <div class="thin-scrollbar flex-1 overflow-y-auto">
      <div class="px-3 py-3 space-y-4">
        <!-- 公共频道分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
              公共频道
            </div>
            <button
              v-if="props.isAdmin"
              type="button"
              class="rounded-md px-2 py-1 text-[11px] text-slate-500 hover:bg-white hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              @click="emit('open-create-public')"
            >
              + 新建
            </button>
          </div>
          <div class="space-y-1">
            <button
              v-for="channel in publicChannels"
              :key="channel.id"
              class="group flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm transition"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-800 dark:text-slate-100'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-slate-100'
              "
              @click="selectChannel(channel.id)"
            >
              <Hash class="h-4 w-4 text-slate-400 dark:text-slate-500" />
              <span class="flex-1 truncate">
                # {{ channel.name }}
              </span>
              <span
                v-if="channel.unreadCount"
                class="ml-auto mr-8 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500/80 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <span
                v-if="channel.isMuted"
                class="ml-1 text-slate-400"
                aria-label="已静音"
              >
                <BellOff class="h-3 w-3" />
              </span>
            </button>
          </div>
        </div>

        <!-- 私密房间分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
              私密房间
            </div>
            <div class="flex items-center gap-1">
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded-md px-2 py-1 text-[11px] font-medium text-slate-500 hover:bg-white hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
                @click="showJoinDialog = true"
                title="使用邀请码加入私密房间"
              >
                <Link2 class="h-3.5 w-3.5 opacity-80" />
                加入
              </button>
              <button
                type="button"
                class="rounded-md px-2 py-1 text-[11px] font-medium text-slate-500 hover:bg-white hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
                @click="emit('open-create-private')"
              >
                + 新建
              </button>
            </div>
          </div>
          <div v-if="deleteError" class="px-2 pt-1 text-[11px] text-rose-600 dark:text-rose-400">
            {{ deleteError }}
          </div>
          <div class="space-y-1">
            <div
              v-for="channel in privateRooms"
              :key="channel.id"
              class="group relative flex w-full items-center gap-2 rounded-md px-2 py-1.5 pr-10 text-left text-sm transition"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-800 dark:text-slate-100'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-slate-100'
              "
            >
              <button class="flex min-w-0 flex-1 items-center gap-2 pr-8 text-left" @click="selectChannel(channel.id)">
                <MessageCircle class="h-4 w-4 shrink-0 text-slate-400 dark:text-slate-500" />
                <span class="truncate">
                  {{ channel.name }}
                </span>
              </button>
              <span
                v-if="channel.unreadCount"
                class="absolute right-10 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500/80 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <button
                v-if="canDeletePrivateRoom(channel)"
                type="button"
                class="absolute right-1 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-rose-50 hover:text-rose-600 group-hover:opacity-100 dark:hover:bg-rose-900/20 dark:hover:text-rose-300"
                title="删除私密房间"
                aria-label="删除私密房间"
                @click.stop="openDeleteDialog(channel)"
              >
                <Trash2 class="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        <div class="h-px bg-border/60 dark:bg-slate-700/50" />

        <!-- 私信分组 -->
        <div>
          <div class="mb-1 flex items-center justify-between px-2">
            <div class="text-[11px] font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
              私信
            </div>
            <button
              type="button"
              class="rounded-md px-2 py-1 text-[11px] text-slate-500 hover:bg-white hover:text-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
              @click="emit('open-create-dm')"
            >
              + 新建
            </button>
          </div>
          <div class="space-y-1">
            <div
              v-for="channel in dmChannels"
              :key="channel.id"
              class="group relative flex w-full items-center gap-2 rounded-md px-2 py-1.5 pr-16 text-left text-sm transition"
              :class="
                channel.id === activeChannelId
                  ? 'bg-white text-slate-900 shadow-sm dark:bg-slate-800 dark:text-slate-100'
                  : 'text-slate-700 hover:bg-white hover:text-slate-900 dark:text-slate-300 dark:hover:bg-slate-800 dark:hover:text-slate-100'
              "
            >
              <button class="flex min-w-0 flex-1 items-center gap-2 pr-8 text-left" @click="selectChannel(channel.id)">
                <User class="h-4 w-4 shrink-0 text-slate-400 dark:text-slate-500" />
                <span class="truncate">
                  {{ channel.name }}
                </span>
              </button>
              <span
                v-if="channel.unreadCount"
                class="absolute right-16 inline-flex h-5 min-w-[1.5rem] items-center justify-center rounded-full bg-emerald-500/80 px-1.5 text-[10px] text-white"
              >
                {{ channel.unreadCount }}
              </span>
              <button
                type="button"
                class="absolute right-1 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-slate-100 hover:text-slate-700 group-hover:opacity-100 dark:hover:bg-slate-700 dark:hover:text-slate-200"
                title="清空对话（仅自己）"
                aria-label="清空对话"
                @click.stop="openClearDmDialog(channel)"
              >
                <Eraser class="h-4 w-4" />
              </button>
              <button
                type="button"
                class="absolute right-8 top-1/2 flex h-7 w-7 -translate-y-1/2 items-center justify-center rounded text-slate-400 opacity-0 transition hover:bg-rose-50 hover:text-rose-600 group-hover:opacity-100 dark:hover:bg-rose-900/20 dark:hover:text-rose-300"
                title="删除对话框（仅自己）"
                aria-label="删除对话框"
                @click.stop="openHideDmDialog(channel)"
              >
                <Trash2 class="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部：设置按钮 -->
    <div class="px-3 py-3">
      <button
        @click="toggleSettingsMenu"
        ref="settingsButtonRef"
        class="flex h-9 w-full items-center justify-center gap-1.5 rounded-full border border-emerald-100 bg-white/90 text-[11px] text-emerald-600 hover:bg-emerald-50 dark:border-emerald-800/30 dark:bg-slate-800/90 dark:text-emerald-400 dark:hover:bg-slate-700/90"
        aria-label="打开设置"
      >
        <Settings class="h-3.5 w-3.5" />
        设置
      </button>
    </div>

    <!-- 设置菜单 -->
    <SettingsMenu
      :visible="showSettingsMenu"
      :position="settingsMenuPosition"
      @close="closeSettingsMenu"
    />

    <!-- 使用邀请码加入弹窗 -->
    <JoinByInviteDialog
      :visible="showJoinDialog"
      @close="showJoinDialog = false"
      @joined="handleJoinedByInvite"
    />

    <!-- 退出登录确认对话框 -->
    <ConfirmDialog
      v-model:visible="showLogoutDialog"
      title="退出登录"
      message="确定要退出登录吗？退出后需要重新登录才能使用。"
      confirm-text="退出"
      cancel-text="取消"
      @confirm="handleLogoutConfirm"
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
import { computed, ref, nextTick } from "vue";
import { BellOff, Eraser, Hash, Link2, LogOut, MessageCircle, Settings, Trash2, User } from "lucide-vue-next";
import type { Channel } from "../types";
import { clearDmConversation, deletePrivateRoom, hideDmConversation } from "../api";
import ConfirmDialog from "./ConfirmDialog.vue";
import SettingsMenu from "./SettingsMenu.vue";
import JoinByInviteDialog from "./JoinByInviteDialog.vue";
import { useToast } from "../composables/useToast";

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
        name: user.name || "Unknown",
        title: user.title || "在线",
        avatarColor: "#38bdf8", // 可以后续从用户数据中获取
        avatarUrl: user.avatarUrl,
      };
    } catch {
      return {
        name: "Unknown",
        title: "在线",
        avatarColor: "#38bdf8",
      };
    }
  }
  return {
    name: "Unknown",
    title: "在线",
    avatarColor: "#38bdf8",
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

const showLogoutDialog = ref(false);
const showSettingsMenu = ref(false);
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
const settingsButtonRef = ref<HTMLButtonElement | null>(null);
const settingsMenuPosition = ref({ top: 0, left: 0 });

const toggleSettingsMenu = async () => {
  if (showSettingsMenu.value) {
    showSettingsMenu.value = false;
  } else {
    await nextTick();
    if (settingsButtonRef.value) {
      const rect = settingsButtonRef.value.getBoundingClientRect();
      // 菜单位置：在按钮上方，右对齐
      // 菜单宽度 w-44 = 176px，加上一些边距
      settingsMenuPosition.value = {
        top: rect.top - 110, // 菜单高度约 100px + 间距
        left: rect.right - 176, // 菜单宽度 176px (w-44)，右对齐
      };
    }
    showSettingsMenu.value = true;
  }
};

const closeSettingsMenu = () => {
  showSettingsMenu.value = false;
};

const handleLogout = () => {
  showLogoutDialog.value = true;
};

const handleLogoutConfirm = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("user");
  emit("logout");
};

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

const wrapperClass = computed(() => props.wrapperClass);
</script>
