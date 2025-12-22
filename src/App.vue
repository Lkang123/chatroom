<template>
  <CreateChannelDialog
    :visible="isCreateDialogOpen"
    :mode="createDialogMode"
    :isAdmin="currentUserRole === 'ADMIN'"
    @close="closeCreateDialog"
    @created="handleChannelCreated"
  />
  <ToastHost />
  <!-- 检查登录状态中：显示加载状态 -->
  <div v-if="isCheckingAuth" class="flex h-screen w-full items-center justify-center bg-[#f6fbf2] text-slate-800">
    <div class="text-sm text-slate-500 dark:text-slate-400">加载中...</div>
  </div>

  <!-- 未登录：显示登录页 -->
  <LoginPage v-else-if="!isLoggedIn" @login-success="handleLoginSuccess" />

  <!-- 已登录：显示聊天室主界面 -->
  <!--
    整个页面是一个三栏布局的聊天室：
    - 左边：频道列表和语音状态（Sidebar）
    - 中间：当前频道的聊天内容（ChatMain）
    - 右边：群组简介 / 在线成员 / 文件列表（InfoPanel）
  -->
  <div v-else class="app-shell flex h-screen w-full overflow-hidden bg-[#f6fbf2] text-slate-800">
    <!-- 左侧侧边栏：只在大屏（lg 及以上）显示 -->
    <Sidebar
      class="hidden lg:flex"
      :activeChannelId="activeChannelId"
      :channels="channels"
      :isAdmin="currentUserRole === 'ADMIN'"
      @update:activeChannelId="setActiveChannel"
      @open-create-public="() => openCreateDialog('public')"
      @open-create-private="() => openCreateDialog('private')"
      @open-create-dm="() => openCreateDialog('dm')"
      @channel-deleted="handleChannelDeleted"
      @channel-joined="handleChannelJoined"
      @dm-cleared="handleDmCleared"
      @dm-hidden="handleDmHidden"
      @logout="handleLogout"
    />

    <!-- 中间主聊天区域：始终显示（移动端只保留这一列） -->
    <ChatMain
      :activeChannelId="activeChannelId"
      :channels="channels"
      :messages="allMessages"
      :currentUserId="currentUserId"
      :isAdmin="currentUserRole === 'ADMIN'"
      :typingUsers="typingUsers"
      :hasMore="activeHasMore"
      :isLoadingMore="activeIsLoadingMore"
      :isLoadingInitial="activeIsLoadingInitial"
      v-model:draft="draft"
      @send="handleSend"
      @typing="handleTyping"
      @load-more="handleLoadMore"
      @update:activeChannelId="setActiveChannel"
      @open-mobile-sidebar="openMobileSidebar"
      @leave-channel="handleLeaveChannel"
      @transfer-owner-and-leave="handleTransferOwnerAndLeave"
      @public-channel-deleted="handlePublicChannelDeleted"
    />

    <!-- 移动端：抽屉式侧边栏 -->
    <div
      v-if="isMobileSidebarOpen"
      class="fixed inset-0 z-40 flex lg:hidden"
    >
      <!-- 半透明遮罩，点击即可关闭 -->
      <div class="absolute inset-0 bg-black/60" @click="closeMobileSidebar" />

      <!-- 侧边栏主体 -->
      <Sidebar
        class="relative z-10 flex"
        :activeChannelId="activeChannelId"
        :channels="channels"
        :isAdmin="currentUserRole === 'ADMIN'"
        @update:activeChannelId="(id) => { setActiveChannel(id); closeMobileSidebar(); }"
        @open-create-public="() => openCreateDialog('public')"
        @open-create-private="() => openCreateDialog('private')"
        @open-create-dm="() => openCreateDialog('dm')"
        @channel-deleted="handleChannelDeleted"
        @channel-joined="handleChannelJoined"
        @dm-cleared="handleDmCleared"
        @dm-hidden="handleDmHidden"
        @logout="handleLogout"
      />
    </div>

    <!-- 右侧信息栏：只在大屏（lg 及以上）显示 -->
    <InfoPanel
      class="hidden lg:flex"
      :active-channel-id="activeChannelId"
      :can-manage-invites="canManageInvites"
      :channels="channels"
      :current-user-id="currentUserId"
      :is-admin="currentUserRole === 'ADMIN'"
      @channel-topic-updated="handleChannelTopicUpdated"
    />
  </div>
</template>

<script setup lang="ts">
// 引入 Vue 的响应式工具
import { ref, computed, onMounted, watch } from "vue";

// 引入 API
import {
  getChannels,
  getChannelMessages,
  getUnreadCounts,
  leaveChannel,
  transferChannelOwner,
  type ApiChannel,
  type ApiMessage,
} from "./api";
import { getCurrentUser, logout } from "./api/auth";
import type { Message, Channel, TypingEvent, ReadReceiptEvent } from "./types";
import { useWebSocket } from "./composables/useWebSocket";

// 引入组件
import LoginPage from "./components/LoginPage.vue";
import Sidebar from "./components/Sidebar.vue";
import ChatMain from "./components/ChatMain.vue";
import InfoPanel from "./components/InfoPanel.vue";
import { useToast } from "./composables/useToast";
import CreateChannelDialog from "./components/CreateChannelDialog.vue";
import ToastHost from "./components/ToastHost.vue";

// 登录状态
const isCheckingAuth = ref(true); // 初始为 true，表示正在检查登录状态
const isLoggedIn = ref(false);
const currentUserId = ref<string>("");
const currentUserRole = ref<"ADMIN" | "USER">("USER");

// 频道列表
const channels = ref<Channel[]>([]);

// 当前选中的频道 ID
const activeChannelId = ref<string>("");
const ACTIVE_CHANNEL_STORAGE_KEY = "activeChannelId";

const unreadCountByChannel = ref<Map<string, number>>(new Map());
const originalTitle = typeof document !== "undefined" ? document.title : "";

const activeChannel = computed(() =>
  channels.value.find((c) => c.id === activeChannelId.value)
);

const canManageInvites = computed(() => {
  const channel = activeChannel.value;
  if (!channel) return false;
  if (channel.type !== "text") return false;
  if (channel.visibility !== "PRIVATE") return false;
  // Backend requires being a channel member with OWNER/ADMIN role.
  // Global ADMIN role alone is not sufficient if not a member.
  return channel.myRole === "OWNER" || channel.myRole === "ADMIN";
});

// 文本输入框的内容（受控输入）
const draft = ref<string>("");

// 所有消息列表（按频道 ID 分组存储）
const messagesByChannel = ref<Map<string, Message[]>>(new Map());
const messageLimitByChannel = ref<Map<string, number>>(new Map());
const hasMoreByChannel = ref<Map<string, boolean>>(new Map());
const isLoadingMoreByChannel = ref<Map<string, boolean>>(new Map());
const isLoadingInitialByChannel = ref<Map<string, boolean>>(new Map());
const PAGE_SIZE = 50;

// 移动端侧边栏是否打开
const isMobileSidebarOpen = ref(false);
const typingUsers = ref<string[]>([]);

const ws = useWebSocket();
const toast = useToast();
let typingTimeouts = new Map<string, ReturnType<typeof setTimeout>>();
let typingNames = new Map<string, string>();

const createDialogMode = ref<"public" | "private" | "dm" | null>(null);
const isCreateDialogOpen = computed(() => createDialogMode.value !== null);

function handleChannelTopicUpdated(payload: { channelId: string; topic: string }) {
  channels.value = channels.value.map((c) =>
    c.id === payload.channelId ? { ...c, topic: payload.topic } : c
  );
}

function openCreateDialog(mode: "public" | "private" | "dm") {
  createDialogMode.value = mode;
}

function closeCreateDialog() {
  createDialogMode.value = null;
}

async function handleChannelCreated(channelId: string) {
  await loadChannels();
  await setupChannelMessageSubscriptions();
  // 新创建的房间默认没有消息：不主动拉取消息，也不显示“定位到最新消息”的遮罩。
  await setActiveChannel(channelId, { skipLoadMessages: true });
  closeCreateDialog();
  toast.success("创建成功");
}

async function handleChannelDeleted(deletedChannelId: string) {
  if (activeChannelId.value === deletedChannelId) {
    activeChannelId.value = "";
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
  }
  await loadChannels();
  await setupChannelMessageSubscriptions();
  if (activeChannelId.value) {
    await setActiveChannel(activeChannelId.value);
  }
}

async function handleChannelJoined(channelId: string) {
  await loadChannels();
  await setupChannelMessageSubscriptions();
  await setActiveChannel(channelId);
}

async function handleDmCleared(channelId: string) {
  // 本地先清空，避免用户看到旧消息；服务端会用 clearedAt 过滤。
  messagesByChannel.value.set(channelId, []);
  messageLimitByChannel.value.set(channelId, PAGE_SIZE);
  hasMoreByChannel.value.set(channelId, false);
  isLoadingMoreByChannel.value.set(channelId, false);
  setUnreadCount(channelId, 0);
  if (activeChannelId.value === channelId) {
    await loadChannelMessages(channelId);
  }
}

async function handleDmHidden(channelId: string) {
  if (activeChannelId.value === channelId) {
    activeChannelId.value = "";
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
  }
  await loadChannels();
  await setupChannelMessageSubscriptions();
  if (activeChannelId.value) {
    await setActiveChannel(activeChannelId.value);
  }
}

function pickFallbackChannelId(): string {
  const publicChannel = channels.value.find((c) => (c.visibility || "").toUpperCase() === "PUBLIC");
  return (publicChannel || channels.value[0])?.id || "";
}

async function handleLeaveChannel(channelId: string) {
  try {
    await leaveChannel(Number(channelId));
    toast.success("已离开房间");
  } catch (error) {
    console.error("Failed to leave channel:", error);
    toast.error("离开失败", error instanceof Error ? error.message : String(error));
    if (isAuthExpiredError(error)) handleLogout();
    return;
  }

  if (activeChannelId.value === channelId) {
    activeChannelId.value = "";
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
  }
  await loadChannels();
  await setupChannelMessageSubscriptions();
  const nextId = pickFallbackChannelId();
  if (nextId) await setActiveChannel(nextId);
}

async function handleTransferOwnerAndLeave(payload: { channelId: string; newOwnerUserId: number }) {
  try {
    await transferChannelOwner(Number(payload.channelId), payload.newOwnerUserId);
    await leaveChannel(Number(payload.channelId));
    toast.success("已转让房主并离开");
  } catch (error) {
    console.error("Failed to transfer owner and leave:", error);
    toast.error("操作失败", error instanceof Error ? error.message : String(error));
    if (isAuthExpiredError(error)) handleLogout();
    return;
  }

  if (activeChannelId.value === payload.channelId) {
    activeChannelId.value = "";
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
  }
  await loadChannels();
  await setupChannelMessageSubscriptions();
  const nextId = pickFallbackChannelId();
  if (nextId) await setActiveChannel(nextId);
}

async function handlePublicChannelDeleted(deletedChannelId: string) {
  if (activeChannelId.value === deletedChannelId) {
    activeChannelId.value = "";
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
  }
  await loadChannels();
  await setupChannelMessageSubscriptions();
  const nextId = pickFallbackChannelId();
  if (nextId) await setActiveChannel(nextId);
}

function isAuthExpiredError(error: unknown): boolean {
  return error instanceof Error && error.message.includes("登录已过期");
}

// 将 API 返回的数据转换为前端类型
type MessageAuthor = {
  id: string;
  name: string;
  avatarUrl?: string;
  avatarSeed?: string;
  title?: string;
  status?: "online" | "idle" | "dnd" | "offline";
};

const knownAuthorsById = new Map<string, MessageAuthor>();

function readStoredUser(): { id: string; name?: string; avatarUrl?: string; avatarSeed?: string; title?: string } | null {
  try {
    const raw = localStorage.getItem("user");
    if (!raw) return null;
    const u = JSON.parse(raw) as { id?: number | string; name?: string; avatarUrl?: string; avatarSeed?: string; title?: string };
    const id = normalizeId(u?.id);
    if (!u || !id) return null;
    return { id, name: u.name, avatarUrl: u.avatarUrl, avatarSeed: u.avatarSeed, title: u.title };
  } catch {
    return null;
  }
}

function normalizeId(value: unknown): string {
  if (value == null) return "";
  if (typeof value === "string" || typeof value === "number") return String(value);
  if (typeof value === "object") {
    const v = value as { id?: unknown; value?: unknown };
    if (v.id != null) return normalizeId(v.id);
    if (v.value != null) return normalizeId(v.value);
  }
  return "";
}

function toMessageAuthor(authorLike: unknown, fallbackId: string, currentUserId: string): MessageAuthor {
  const stored = readStoredUser();
  if (fallbackId && stored && fallbackId === stored.id) {
    const a: MessageAuthor = {
      id: stored.id,
      name: stored.name || "",
      avatarUrl: stored.avatarUrl,
      avatarSeed: stored.avatarSeed,
      title: stored.title,
      status: "online",
    };
    knownAuthorsById.set(a.id, a);
    return a;
  }

  if (authorLike && typeof authorLike === "object") {
    const a = authorLike as any;
    const id = normalizeId(a.id) || fallbackId;
    const name = typeof a.name === "string" ? a.name : "";
    const statusRaw = typeof a.status === "string" ? a.status.toLowerCase() : "";
    const status =
      statusRaw === "online" || statusRaw === "idle" || statusRaw === "dnd" || statusRaw === "offline"
        ? (statusRaw as MessageAuthor["status"])
        : "online";
    const next: MessageAuthor = {
      id,
      name,
      avatarUrl: typeof a.avatarUrl === "string" ? a.avatarUrl : undefined,
      avatarSeed: typeof a.avatarSeed === "string" ? a.avatarSeed : undefined,
      title: typeof a.title === "string" ? a.title : undefined,
      status,
    };
    const cached =
      (stored && id && stored.id === id
        ? { id: stored.id, name: stored.name, avatarUrl: stored.avatarUrl, avatarSeed: stored.avatarSeed, title: stored.title }
        : null) ||
      (id ? knownAuthorsById.get(id) : undefined);
    if (cached) {
      if (!next.name && cached.name) next.name = cached.name;
      if (!next.avatarUrl && cached.avatarUrl) next.avatarUrl = cached.avatarUrl;
      if (!next.avatarSeed && cached.avatarSeed) next.avatarSeed = cached.avatarSeed;
      if (!next.title && cached.title) next.title = cached.title;
    }
    if (next.id) knownAuthorsById.set(next.id, next);
    return next;
  }

  const cached = fallbackId ? knownAuthorsById.get(fallbackId) : undefined;
  if (cached) return cached;

  return { id: fallbackId || currentUserId, name: "" };
}

function apiChannelToChannel(api: ApiChannel): Channel {
  const visibility = api.visibility ?? (api.type === "dm" ? "PRIVATE" : "PUBLIC");
  return {
    id: String(api.id),
    name: api.displayName || api.name,
    type: api.type as "text" | "dm",
    category:
      api.type === "dm"
        ? "Direct Messages"
        : visibility === "PRIVATE"
          ? "Private Rooms"
          : "Public Channels",
	    topic: api.topic,
	    createdAt: api.createdAt,
	    visibility,
	    myRole: api.myRole,
	    memberCount: api.memberCount,
	    isHidden: api.type === "dm" ? Boolean(api.isHidden) : false,
	    slowModeSeconds: Number.isFinite(api.slowModeSeconds) ? api.slowModeSeconds : 0,
	  };
	}

function apiMessageToMessage(api: any, currentUserId: string): Message {
  const rawAuthor = api?.author;
  const authorId =
    normalizeId(rawAuthor && typeof rawAuthor === "object" ? rawAuthor.id : rawAuthor) ||
    normalizeId(api?.authorId);
  const author = toMessageAuthor(rawAuthor, authorId, currentUserId);
  if (author.id) knownAuthorsById.set(author.id, author);

	  return {
	    id: String(api?.id),
	    channelId: String(api?.channelId),
	    authorId,
	    content: String(api?.content ?? ""),
	    announcement: Boolean(api?.announcement),
	    revoked: Boolean(api?.revoked),
	    revokedAt: api?.revokedAt,
	    revokedReason: api?.revokedReason,
	    pinned: Boolean(api?.pinned),
	    pinnedAt: api?.pinnedAt,
    replyTo: api.replyTo
      ? {
          id: String(api.replyTo.id),
          authorName: api.replyTo.authorName,
          contentPreview: api.replyTo.contentPreview,
          deleted: api.replyTo.deleted,
        }
      : null,
    createdAt: String(api?.createdAt ?? new Date().toISOString()),
    isMine: authorId === currentUserId,
    readCount: Number.isFinite(api?.readCount) ? api.readCount : 0,
    isReadByMe: Boolean(api?.isReadByMe),
    tempId: api?.tempId,
    // 保留 author 信息供前端使用
    author,
  } as Message & { author: any };
}

// 加载频道列表
async function loadChannels() {
  try {
    const apiChannels = await getChannels();
    channels.value = apiChannels.map(apiChannelToChannel);

    const saved = localStorage.getItem(ACTIVE_CHANNEL_STORAGE_KEY) ?? "";
    const preferred = activeChannelId.value || saved;
    const preferredExists = preferred && channels.value.some((c) => c.id === preferred);

    if (preferredExists) {
      activeChannelId.value = preferred;
    } else if (channels.value.length > 0) {
      activeChannelId.value = channels.value[0].id;
    } else {
      activeChannelId.value = "";
    }

    if (activeChannelId.value) {
      localStorage.setItem(ACTIVE_CHANNEL_STORAGE_KEY, activeChannelId.value);
    }

    // 未读数刷新不阻塞首屏渲染（避免刷新时感觉“卡住”）
    refreshUnreadCounts();
  } catch (error) {
    console.error("Failed to load channels:", error);
    toast.error(
      "加载频道失败",
      `${error instanceof Error ? error.message : String(error)}（请确认后端在运行：http://localhost:8080）`
    );
    if (isAuthExpiredError(error)) handleLogout();
  }
}

function setUnreadCount(channelId: string, count: number) {
  const next = new Map(unreadCountByChannel.value);
  next.set(channelId, Math.max(0, count));
  unreadCountByChannel.value = next;

  const idx = channels.value.findIndex((c) => c.id === channelId);
  if (idx >= 0) {
    channels.value[idx] = { ...channels.value[idx], unreadCount: next.get(channelId) ?? 0 };
  }
}

async function refreshUnreadCounts() {
  try {
    const res = await getUnreadCounts();
    const next = new Map<string, number>();
    (res.items || []).forEach((item) => {
      const id = item?.channelId != null ? String(item.channelId) : "";
      if (!id) return;
      const count = Number(item.unreadCount ?? 0);
      next.set(id, Number.isFinite(count) ? Math.max(0, count) : 0);
    });
    unreadCountByChannel.value = next;
    channels.value = channels.value.map((c) => ({
      ...c,
      unreadCount: next.get(c.id) ?? 0,
    }));
  } catch (error) {
    console.warn("Failed to load unread counts:", error);
  }
}

function bumpUnreadCount(channelId: string, delta: number) {
  const prev = unreadCountByChannel.value.get(channelId) ?? 0;
  setUnreadCount(channelId, prev + delta);
}

// 加载频道消息
async function loadChannelMessages(channelId: string) {
  {
    const next = new Map(isLoadingInitialByChannel.value);
    next.set(channelId, true);
    isLoadingInitialByChannel.value = next;
  }
  try {
    const currentLimit = messageLimitByChannel.value.get(channelId) ?? PAGE_SIZE;
    messageLimitByChannel.value.set(channelId, currentLimit);

    const response = await getChannelMessages(Number(channelId), currentLimit);
    const fetched = response.items.map((m) =>
      apiMessageToMessage(m, currentUserId.value)
    );

    const existing = messagesByChannel.value.get(channelId) || [];
    const merged = new Map<string, Message>();
    existing.forEach((m) => merged.set(m.id, m));
    fetched.forEach((m) => merged.set(m.id, m));

    // 保留还没被回填的乐观消息（temp-*）
    existing
      .filter((m) => m.id.startsWith("temp-") && !merged.has(m.id))
      .forEach((m) => merged.set(m.id, m));

    messagesByChannel.value.set(channelId, Array.from(merged.values()));
    hasMoreByChannel.value.set(channelId, Boolean(response.hasMore));
  } catch (error) {
    console.error("Failed to load messages:", error);
    messagesByChannel.value.set(channelId, []);
    hasMoreByChannel.value.set(channelId, false);
    toast.error(
      "加载消息失败",
      error instanceof Error ? error.message : String(error)
    );
    if (isAuthExpiredError(error)) handleLogout();
  } finally {
    const next = new Map(isLoadingInitialByChannel.value);
    next.set(channelId, false);
    isLoadingInitialByChannel.value = next;
  }
}

async function loadMoreMessages(channelId: string) {
  const isLoading = isLoadingMoreByChannel.value.get(channelId);
  if (isLoading) return;
  const hasMore = hasMoreByChannel.value.get(channelId);
  if (hasMore === false) return;

  isLoadingMoreByChannel.value.set(channelId, true);
  try {
    const prevLimit = messageLimitByChannel.value.get(channelId) ?? PAGE_SIZE;
    const nextLimit = prevLimit + PAGE_SIZE;
    messageLimitByChannel.value.set(channelId, nextLimit);

    const response = await getChannelMessages(Number(channelId), nextLimit);
    const fetched = response.items.map((m) =>
      apiMessageToMessage(m, currentUserId.value)
    );

    const existing = messagesByChannel.value.get(channelId) || [];
    const merged = new Map<string, Message>();
    existing.forEach((m) => merged.set(m.id, m));
    fetched.forEach((m) => merged.set(m.id, m));
    existing
      .filter((m) => m.id.startsWith("temp-") && !merged.has(m.id))
      .forEach((m) => merged.set(m.id, m));

    messagesByChannel.value.set(channelId, Array.from(merged.values()));
    hasMoreByChannel.value.set(channelId, Boolean(response.hasMore));
  } catch (error) {
    console.error("Failed to load more messages:", error);
    toast.error(
      "加载更多失败",
      error instanceof Error ? error.message : String(error)
    );
    if (isAuthExpiredError(error)) handleLogout();
  } finally {
    isLoadingMoreByChannel.value.set(channelId, false);
  }
}

// 切换当前频道
const setActiveChannel = async (id: string, opts?: { skipLoadMessages?: boolean }) => {
  activeChannelId.value = id;
  if (id) localStorage.setItem(ACTIVE_CHANNEL_STORAGE_KEY, id);
  if (id) setUnreadCount(id, 0);
  if (id && !opts?.skipLoadMessages) {
    await loadChannelMessages(id);
  } else if (id) {
    // 确保新频道在 UI 上是“空列表”，且不触发加载更多逻辑
    if (!messagesByChannel.value.has(id)) messagesByChannel.value.set(id, []);
    messageLimitByChannel.value.set(id, PAGE_SIZE);
    hasMoreByChannel.value.set(id, false);
    isLoadingMoreByChannel.value.set(id, false);
  }
  typingTimeouts.forEach((t) => clearTimeout(t));
  typingTimeouts = new Map();
  typingNames = new Map();
  typingUsers.value = [];
  try {
    await setupWsSubscriptions();
  } catch (e) {
    console.warn("WebSocket subscriptions failed:", e);
  }
};

// 打开 / 关闭移动端侧边栏
const openMobileSidebar = () => {
  isMobileSidebarOpen.value = true;
};

const closeMobileSidebar = () => {
  isMobileSidebarOpen.value = false;
};

function updateTypingUsers() {
  typingUsers.value = Array.from(typingNames.values());
}

// 发送一条新消息到当前频道
const handleSend = async (payload: { content: string; replyToMessageId?: string; replyTo?: any }) => {
  if (!activeChannelId.value) return;
  const content = payload.content;

  try {
    const channelId = Number(activeChannelId.value);
    if (!Number.isFinite(channelId)) return;

    const token = localStorage.getItem("token");
    if (!token) throw new Error("未登录");
    await ws.connect(token);

    const tempId = `temp-${Date.now()}-${Math.random().toString(16).slice(2)}`;
    const userRaw = localStorage.getItem("user");
    const user = userRaw ? JSON.parse(userRaw) : null;

    const authorId = currentUserId.value || (user?.id != null ? String(user.id) : "");
    const optimistic = {
      id: tempId,
      tempId,
      channelId: activeChannelId.value,
      authorId,
      content,
      replyTo: payload.replyTo ?? null,
      createdAt: new Date().toISOString(),
      isMine: true,
      readCount: 0,
      isReadByMe: false,
      author: user
        ? {
            id: String(user.id),
            name: user.name,
            avatarUrl: user.avatarUrl,
            avatarSeed: user.avatarSeed,
            title: user.title,
            status: "online",
          }
        : undefined,
    } as any as Message;

    // 添加到消息列表
    const channelMessages = messagesByChannel.value.get(activeChannelId.value) || [];
    channelMessages.push(optimistic);
    messagesByChannel.value.set(activeChannelId.value, channelMessages);

    const replyToIdNum = payload.replyToMessageId ? Number(payload.replyToMessageId) : NaN;
    ws.send(`/app/chat/${channelId}`, {
      content,
      tempId,
      ...(Number.isFinite(replyToIdNum) ? { replyToMessageId: replyToIdNum } : {}),
    });
  } catch (error) {
    console.error("Failed to send message:", error);
    toast.error("发送失败", error instanceof Error ? error.message : String(error));
    if (isAuthExpiredError(error) || (error instanceof Error && error.message.includes("未登录"))) {
      handleLogout();
    }
  }
};

const handleTyping = async (isTyping: boolean) => {
  if (!activeChannelId.value) return;
  const channelId = Number(activeChannelId.value);
  if (!Number.isFinite(channelId)) return;

  const token = localStorage.getItem("token");
  if (!token) return;

  try {
    await ws.connect(token);
    ws.send(`/app/typing/${channelId}`, { isTyping });
  } catch {
    // ignore
  }
};

async function setupWsSubscriptions() {
  if (!isLoggedIn.value) return;
  if (!activeChannelId.value) return;

  const channelId = Number(activeChannelId.value);
  if (!Number.isFinite(channelId)) return;

  const token = localStorage.getItem("token");
  if (!token) return;

  await ws.connect(token);

  ws.subscribe<{ message?: string }>(`/user/queue/errors`, (event) => {
    const msg = (event?.message || "").trim();
    if (msg) toast.error(msg);
  });

  ws.subscribe<TypingEvent>(`/topic/typing/${channelId}`, (event) => {
    const userId = String(event.userId);
    if (userId === currentUserId.value) return;

    if (!event.isTyping) {
      typingNames.delete(userId);
      const timeout = typingTimeouts.get(userId);
      if (timeout) clearTimeout(timeout);
      typingTimeouts.delete(userId);
      updateTypingUsers();
      return;
    }

    typingNames.set(userId, event.userName);
    const existingTimeout = typingTimeouts.get(userId);
    if (existingTimeout) clearTimeout(existingTimeout);
    typingTimeouts.set(
      userId,
      setTimeout(() => {
        typingNames.delete(userId);
        typingTimeouts.delete(userId);
        updateTypingUsers();
      }, 3000)
    );
    updateTypingUsers();
  });

  ws.subscribe<ReadReceiptEvent>(`/topic/read/${channelId}`, (event) => {
    const channelKey = String(event.channelId);
    const channelMessages = messagesByChannel.value.get(channelKey);
    if (!channelMessages) return;

    const messageId = String(event.messageId);
    const idx = channelMessages.findIndex((m) => m.id === messageId);
    if (idx < 0) return;

    const updated = { ...channelMessages[idx], readCount: event.readCount } as Message;
    channelMessages.splice(idx, 1, updated);
    messagesByChannel.value.set(channelKey, channelMessages);
  });
}

let subscribedMessageChannelIds = new Set<string>();

async function setupChannelMessageSubscriptions() {
  if (!isLoggedIn.value) return;
  const token = localStorage.getItem("token");
  if (!token) return;
  ws.connect(token).catch((e) => console.warn("WebSocket connect failed:", e));

  const desired = new Set<string>();
  for (const c of channels.value) {
    const idNum = Number(c.id);
    if (!Number.isFinite(idNum)) continue;
    desired.add(String(idNum));
  }

  for (const id of Array.from(subscribedMessageChannelIds)) {
    if (!desired.has(id)) {
      ws.unsubscribe(`/topic/channel/${id}`);
      subscribedMessageChannelIds.delete(id);
    }
  }

  for (const id of Array.from(desired)) {
    if (subscribedMessageChannelIds.has(id)) continue;
    ws.subscribe<ApiMessage>(`/topic/channel/${id}`, (apiMsg) => {
      const channelKey = String(apiMsg.channelId);
      const msg = apiMessageToMessage(apiMsg, currentUserId.value);

      const existing = messagesByChannel.value.get(channelKey) || [];
      const next = existing.slice();

      if (apiMsg.tempId) {
        const idx = next.findIndex((m) => m.id === apiMsg.tempId);
        if (idx >= 0) {
          const optimistic = next[idx] as Message & { author?: any };
          const merged = {
            ...optimistic,
            ...msg,
          } as Message & { author?: any };
          if (!merged.authorId && optimistic.authorId) merged.authorId = optimistic.authorId;
          if (merged.isMine == null) {
            merged.isMine = optimistic.isMine ?? (merged.authorId === currentUserId.value);
          }
          if (!merged.replyTo && optimistic.replyTo) merged.replyTo = optimistic.replyTo;
          if (!merged.author && optimistic.author) merged.author = optimistic.author;
          if (merged.author && optimistic.author) {
            merged.author = {
              ...optimistic.author,
              ...merged.author,
              avatarUrl: merged.author.avatarUrl || optimistic.author.avatarUrl,
              avatarSeed: merged.author.avatarSeed || optimistic.author.avatarSeed,
              title: merged.author.title || optimistic.author.title,
              name: merged.author.name || optimistic.author.name,
            };
          }
          next.splice(idx, 1, merged);
          messagesByChannel.value.set(channelKey, next);
          return;
        }
      }

      const existingIdx = next.findIndex((m) => m.id === msg.id);
      if (existingIdx >= 0) {
        const prevMsg = next[existingIdx] as any;
        const merged = { ...prevMsg, ...msg } as any;
        // preserve optimistic author/avatar
        if (prevMsg?.author && merged?.author) {
          merged.author = {
            ...prevMsg.author,
            ...merged.author,
            avatarUrl: merged.author.avatarUrl || prevMsg.author.avatarUrl,
            avatarSeed: merged.author.avatarSeed || prevMsg.author.avatarSeed,
            title: merged.author.title || prevMsg.author.title,
            name: merged.author.name || prevMsg.author.name,
          };
        }
        next.splice(existingIdx, 1, merged);
      } else {
        next.push(msg);
      }
      messagesByChannel.value.set(channelKey, next);

      const isActive = channelKey === activeChannelId.value;
      const isMine = msg.isMine === true || msg.authorId === currentUserId.value;
      // 当前就在这个房间时不计入“未读提醒”，房间内由 ChatMain 的“新消息提示条”处理。
      if (!isMine && !isActive) {
        bumpUnreadCount(channelKey, 1);
      }

      // 如果是被“删除/隐藏”的私信，有新消息时自动恢复显示。
      const idxChannel = channels.value.findIndex((c) => c.id === channelKey);
      if (idxChannel >= 0 && channels.value[idxChannel].isHidden) {
        channels.value[idxChannel] = { ...channels.value[idxChannel], isHidden: false };
      }
    });
    subscribedMessageChannelIds.add(id);
  }
}

// 计算当前频道的所有消息
const allMessages = computed(() => {
  if (activeChannelId.value) {
    return messagesByChannel.value.get(activeChannelId.value) || [];
  }
  return [];
});

const activeHasMore = computed(() => {
  if (!activeChannelId.value) return false;
  return Boolean(hasMoreByChannel.value.get(activeChannelId.value));
});

const activeIsLoadingMore = computed(() => {
  if (!activeChannelId.value) return false;
  return Boolean(isLoadingMoreByChannel.value.get(activeChannelId.value));
});

const activeIsLoadingInitial = computed(() => {
  if (!activeChannelId.value) return false;
  return Boolean(isLoadingInitialByChannel.value.get(activeChannelId.value));
});

const handleLoadMore = async () => {
  if (!activeChannelId.value) return;
  await loadMoreMessages(activeChannelId.value);
};

// 检查登录状态
async function checkLoginStatus() {
  isCheckingAuth.value = true;
  const token = localStorage.getItem("token");
  if (!token) {
    isLoggedIn.value = false;
    isCheckingAuth.value = false;
    return;
  }

  try {
    const user = await getCurrentUser();
    currentUserId.value = String(user.id);
    currentUserRole.value = user.role ?? "USER";
    isLoggedIn.value = true;
    try {
      ws.connect(token).catch((e) => console.warn("WebSocket connect failed:", e));
    } catch (e) {
      console.warn("WebSocket connect failed:", e);
    }
  } catch (error) {
    // token 无效，清除登录状态
    if (error instanceof Error) toast.error(error.message);
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    isLoggedIn.value = false;
  } finally {
    isCheckingAuth.value = false;
  }
}

// 登录成功回调
const handleLoginSuccess = async () => {
  await checkLoginStatus();
  if (isLoggedIn.value) {
    await loadChannels();
    await setupChannelMessageSubscriptions();
    if (activeChannelId.value) {
      await loadChannelMessages(activeChannelId.value);
    }
    try {
      await setupWsSubscriptions();
    } catch (e) {
      console.warn("WebSocket subscriptions failed:", e);
    }
  }
};

// 退出登录
const handleLogout = async () => {
  try {
    await logout();
  } catch (err) {
    console.warn("Logout request failed:", err);
  } finally {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    localStorage.removeItem(ACTIVE_CHANNEL_STORAGE_KEY);
    isLoggedIn.value = false;
    currentUserId.value = "";
    currentUserRole.value = "USER";
    channels.value = [];
    activeChannelId.value = "";
    unreadCountByChannel.value = new Map();
    subscribedMessageChannelIds = new Set();
    if (typeof document !== "undefined") document.title = originalTitle;
    messagesByChannel.value.clear();
    messageLimitByChannel.value.clear();
    hasMoreByChannel.value.clear();
    isLoadingMoreByChannel.value.clear();
    isLoadingInitialByChannel.value = new Map();
    typingTimeouts.forEach((t) => clearTimeout(t));
    typingTimeouts = new Map();
    typingNames = new Map();
    typingUsers.value = [];
    ws.disconnect();
  }
};

// 初始化：检查登录状态并加载数据
onMounted(async () => {
  await checkLoginStatus();
  if (isLoggedIn.value) {
    await loadChannels();
    await setupChannelMessageSubscriptions();
    if (activeChannelId.value) {
      await loadChannelMessages(activeChannelId.value);
    }
    try {
      await setupWsSubscriptions();
    } catch (e) {
      console.warn("WebSocket subscriptions failed:", e);
    }
  }
});

const totalUnread = computed(() =>
  Array.from(unreadCountByChannel.value.values()).reduce((sum, n) => sum + n, 0)
);

watch(totalUnread, (n) => {
  if (typeof document === "undefined") return;
  document.title = n > 0 ? `(${n}) ${originalTitle}` : originalTitle;
});
</script>
