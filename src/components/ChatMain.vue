<template>
  <!--
    中间主聊天区：
    - 顶部：当前频道信息（名称 + 说明 + 搜索框）
    - 中部：消息列表（自己的消息靠右，其他人的消息靠左）
    - 底部：输入框区域（文本输入 + 附件图标 + 表情图标 + 发送按钮）
  -->
  <section class="flex min-w-0 flex-1 flex-col bg-chat/90 chat-gradient chat-svg-bg dark:bg-slate-950/90">
    <!-- 顶部：频道标题栏 -->
    <header
      class="flex items-center justify-between border-b border-border/70 px-4 py-3 backdrop-blur-md bg-chat/80 dark:border-slate-700/50 dark:bg-slate-900/80"
    >
      <div class="flex items-center gap-3">
        <!-- 移动端的“频道”按钮：点击后唤起侧边栏抽屉 -->
        <button
          @click="emit('openMobileSidebar')"
            class="mr-1 flex h-8 w-8 items-center justify-center rounded-md text-slate-300 hover:text-white hover:bg-slate-700/70 dark:text-slate-400 dark:hover:text-slate-200 dark:hover:bg-slate-700 lg:hidden"
        >
          <Menu class="h-4 w-4" />
        </button>

        <!-- 当前频道名称 + 描述文案 -->
        <div class="flex items-center gap-2">
          <span
            class="flex h-6 w-6 items-center justify-center rounded-md bg-slate-700/70 text-slate-200 shadow-inner dark:bg-slate-700 dark:text-slate-300"
          >
            {{ currentChannel?.type === "text" ? "#" : "@" }}
          </span>
          <div class="flex flex-col">
            <span class="text-sm font-semibold text-slate-900 dark:text-slate-100">
              {{ currentChannel?.name }}
            </span>
            <span
              v-if="currentChannel?.topic"
              class="max-w-[260px] text-xs text-slate-400 dark:text-slate-500 line-clamp-1"
            >
              {{ currentChannel.topic }}
            </span>
          </div>
        </div>
      </div>

      <!-- 右侧：简单的搜索输入框（仅桌面端显示） -->
      <div class="hidden items-center gap-2 md:flex">
        <div class="relative">
          <Search
            class="pointer-events-none absolute left-2 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-slate-500 dark:text-slate-400"
          />
          <input
            type="text"
            placeholder="在当前频道中搜索..."
            class="h-8 w-48 rounded-md border border-slate-300 bg-white pl-7 pr-2 text-xs text-slate-800 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/70 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-200 dark:placeholder:text-slate-500"
          />
        </div>
      </div>
    </header>

    <!-- 中间：消息列表区域 -->
    <div
      class="flex min-h-0 flex-1 flex-col px-4 py-3 bg-slate-50/95 dark:bg-slate-900/95"
    >
      <div
        ref="listRef"
        @scroll.passive="onListScroll"
        class="thin-scrollbar relative flex-1 overflow-y-auto rounded-xl bg-white/95 dark:bg-slate-800/95 p-4 pb-6 chat-svg-panel"
        style="overflow-anchor: none;"
      >
        <div
          v-if="props.hasMore || props.isLoadingMore"
          class="mb-2 flex items-center justify-center text-[11px] text-slate-500 dark:text-slate-400"
        >
          <span v-if="props.isLoadingMore">加载更多…</span>
          <span v-else>上滑加载更多</span>
        </div>

        <div
          class="space-y-3"
          :class="isHydrating ? 'opacity-0' : 'opacity-100'"
        >
          <!-- 遍历当前频道下的所有消息，一条条渲染出来 -->
          <template v-for="(msg, index) in channelMessages" :key="msg.id">
          <!-- 日期分割线：当前消息是“今天”的第一条时，在上方插入分割线 -->
          <div
            v-if="showTodayDivider(msg, index)"
            class="my-4 flex items-center justify-center text-[11px] text-slate-500 dark:text-slate-400"
          >
            <div class="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
            <span
              class="mx-3 rounded-full border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-800 px-3 py-0.5 text-slate-500 dark:text-slate-400"
            >
              今天
            </span>
            <div class="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
          </div>

          <!-- 单条消息块（左右区分，每条消息都显示名字和时间） -->
          <div
            class="flex w-full items-center gap-3"
            :class="messageAlignClass(msg, index)"
            :data-message-id="msg.id"
          >
            <!-- 左侧头像（别人的消息） -->
            <div
              v-if="!isMine(msg)"
              class="flex-shrink-0"
            >
              <img
                v-if="authorOf(msg)?.avatarUrl"
                :src="authorOf(msg)?.avatarUrl"
                :alt="authorOf(msg)?.name"
                class="h-10 w-10 rounded-full object-cover"
              />
              <div
                v-else
                class="flex h-10 w-10 items-center justify-center rounded-full text-sm font-semibold text-white"
                :style="{ backgroundColor: getAvatarColor(authorOf(msg)?.name || '') }"
              >
                {{ initials(authorOf(msg)?.name || "") }}
              </div>
            </div>

            <!-- 中间：名字、时间、消息气泡 -->
            <div
              class="flex max-w-[70%] flex-1 flex-col min-w-0"
              :class="isMine(msg) ? 'items-end' : 'items-start'"
            >
              <!-- 名字和时间（每条消息都显示） -->
              <div
                class="mb-1 flex items-baseline gap-2"
                :class="isMine(msg) ? 'flex-row-reverse' : ''"
              >
                <span class="text-sm font-semibold text-slate-900 dark:text-slate-100">
                  {{ authorOf(msg)?.name }}
                </span>
                <div class="flex items-baseline gap-1" :class="isMine(msg) ? 'flex-row-reverse' : ''">
                  <span class="text-xs text-slate-500 dark:text-slate-400">
                    {{ formatTime(msg.createdAt) }}
                  </span>
                  <span v-if="isMine(msg)" class="relative select-none">
                    <button
                      v-if="currentChannel?.type !== 'dm'"
                      type="button"
                      class="text-xs text-slate-400 hover:text-slate-600 dark:text-slate-500 dark:hover:text-slate-300"
                      @click="openReadPanel(msg)"
                    >
                      {{ readIndicatorText(msg) }}
                    </button>
                    <span
                      v-else
                      class="text-xs text-slate-400 dark:text-slate-500"
                    >
                      {{ readIndicatorText(msg) }}
                    </span>
                  </span>
                </div>
              </div>

              <!-- 消息气泡 -->
              <div
                class="relative group max-w-full"
              >
                <button
                  type="button"
                  class="pointer-events-auto absolute top-1/2 -translate-y-1/2 rounded-full bg-white/90 p-1 text-slate-500 opacity-0 shadow-sm ring-1 ring-slate-200 transition hover:text-slate-700 group-hover:opacity-100 dark:bg-slate-900/80 dark:text-slate-400 dark:ring-slate-700 dark:hover:text-slate-200"
                  :class="isMine(msg) ? '-left-8' : '-right-8'"
                  @click="startReply(msg)"
                  aria-label="回复"
                >
                  <Reply class="h-4 w-4" />
                </button>

                <div
                  class="rounded-2xl px-4 py-2.5 text-sm break-words overflow-wrap-anywhere ring-2 ring-transparent"
                  :class="[
                    isMine(msg)
                      ? 'bg-emerald-100 text-emerald-900 rounded-br-sm dark:bg-emerald-900/30 dark:text-emerald-100'
                      : 'bg-slate-100 text-slate-900 rounded-bl-sm dark:bg-slate-700 dark:text-slate-100',
                    highlightedMessageId === msg.id ? 'ring-emerald-400/70 dark:ring-emerald-400/50' : '',
                  ]"
                  style="word-break: break-word; overflow-wrap: anywhere;"
                >
                  <button
                    v-if="msg.replyTo"
                    type="button"
                    class="mb-2 block w-full rounded-lg border-l-2 border-slate-300/70 bg-white/60 px-2 py-1 text-left text-xs text-slate-600 hover:bg-white/80 dark:border-slate-500/60 dark:bg-slate-950/20 dark:text-slate-300 dark:hover:bg-slate-950/30"
                    :class="msg.replyTo.deleted ? 'cursor-default opacity-80' : 'cursor-pointer'"
                    @click="msg.replyTo.deleted ? undefined : jumpToMessage(msg.replyTo.id)"
                  >
                    <span v-if="msg.replyTo.deleted">原消息已删除</span>
                    <span v-else class="line-clamp-1">
                      {{ msg.replyTo.authorName || "未知" }}：{{ msg.replyTo.contentPreview || "" }}
                    </span>
                  </button>

                  {{ msg.content }}
                </div>
              </div>
            </div>

            <!-- 右侧头像（自己的消息） -->
            <div
              v-if="isMine(msg)"
              class="flex-shrink-0"
            >
              <img
                v-if="authorOf(msg)?.avatarUrl"
                :src="authorOf(msg)?.avatarUrl"
                :alt="authorOf(msg)?.name"
                class="h-10 w-10 rounded-full object-cover"
              />
              <div
                v-else
                class="flex h-10 w-10 items-center justify-center rounded-full text-sm font-semibold text-white"
                :style="{ backgroundColor: getAvatarColor(authorOf(msg)?.name || '') }"
              >
                {{ initials(authorOf(msg)?.name || "") }}
              </div>
            </div>
          </div>
          </template>
        </div>

        <div
          v-if="newMessageCount > 0 && !isHydrating"
          class="pointer-events-none sticky bottom-3 z-20 flex w-full justify-center"
        >
          <button
            type="button"
            class="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white shadow-lg shadow-emerald-600/20 hover:bg-emerald-700 dark:shadow-emerald-500/10"
            @click="jumpToLatest"
          >
            <ArrowDown class="h-3.5 w-3.5" />
            有 {{ newMessageCount }} 条新消息
          </button>
        </div>

        <div
          v-if="isHydrating"
          class="pointer-events-none absolute inset-0 flex items-center justify-center rounded-xl bg-white/60 text-xs text-slate-600 backdrop-blur-sm dark:bg-slate-950/40 dark:text-slate-300"
        >
          正在定位到最新消息…
        </div>
      </div>

      <!-- 底部：输入区域 -->
      <div
        class="mt-3 border-t border-slate-200 dark:border-slate-700/50 py-3 px-3 bg-slate-50 dark:bg-slate-900/95 flex flex-col"
      >
        <div v-if="typingUsers?.length" class="mb-2 w-full px-2 text-xs text-slate-500 dark:text-slate-400">
          {{ typingUsers.join("、") }} 正在输入...
        </div>
        <div
          v-if="replyToTarget"
          class="mb-2 flex items-center justify-between gap-2 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs text-slate-700 shadow-sm dark:border-slate-700/60 dark:bg-slate-800 dark:text-slate-200"
        >
          <button
            type="button"
            class="min-w-0 flex-1 truncate text-left"
            @click="jumpToMessage(replyToTarget.id)"
          >
            <span class="inline-flex items-center gap-1.5">
              <Reply class="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400" />
              <span class="truncate">
                回复 {{ authorOf(replyToTarget)?.name || "未知" }}：{{ firstLinePreview(replyToTarget.content) }}
              </span>
            </span>
          </button>
          <button
            type="button"
            class="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:text-slate-400 dark:hover:bg-slate-700 dark:hover:text-slate-200"
            @click="cancelReply"
            aria-label="取消回复"
          >
            <X class="h-4 w-4" />
          </button>
        </div>
        <form class="flex w-full items-center gap-2" @submit.prevent="submit">
          <div class="relative flex-1">
            <!-- 附件图标（只是视觉上的占位） -->
            <div
              class="pointer-events-none absolute inset-y-0 left-0 flex items-center pl-3"
            >
              <Paperclip class="h-4 w-4 text-slate-500 dark:text-slate-400" />
            </div>

            <!-- 文本输入框，使用 v-model:draft 父组件传入的值 -->
            <textarea
              :value="draft"
              @input="onInput"
              @keydown="onKeyDown"
              :placeholder="placeholderText"
              rows="1"
              ref="textareaRef"
              class="min-h-[2.75rem] max-h-32 w-full resize-none rounded-2xl border border-slate-300 bg-white px-9 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/70 overflow-y-auto dark:border-slate-600 dark:bg-slate-800 dark:text-slate-100 dark:placeholder:text-slate-500"
              style="word-break: break-word; overflow-wrap: anywhere;"
            ></textarea>

            <!-- 表情图标（只是视觉上的占位） -->
            <div
              class="pointer-events-none absolute inset-y-0 right-0 flex items-center pr-2"
            >
              <Smile class="h-4 w-4 text-slate-500 dark:text-slate-400" />
            </div>
          </div>

          <!-- 发送按钮 -->
          <button
            type="submit"
            class="flex h-10 w-10 items-center justify-center rounded-full bg-emerald-100 text-emerald-700 hover:bg-emerald-200"
          >
            <Send class="h-4 w-4" />
          </button>
        </form>
      </div>
    </div>
  </section>

  <div
    v-if="isReadPanelOpen"
    class="fixed inset-0 z-40 flex items-center justify-center bg-black/40 px-4"
    @click.self="closeReadPanel"
  >
    <div class="w-[560px] max-w-[92vw] overflow-hidden rounded-2xl bg-white shadow-xl dark:bg-slate-900">
      <div class="flex items-center justify-between border-b border-slate-200 px-4 py-3 dark:border-slate-700/60">
        <span class="text-sm font-semibold text-slate-900 dark:text-slate-100">消息接收人列表</span>
        <button
          type="button"
          class="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-slate-200"
          @click="closeReadPanel"
          aria-label="关闭"
        >
          <X class="h-4 w-4" />
        </button>
      </div>
      <div class="px-4 py-3 text-xs text-slate-500 dark:text-slate-400" v-if="isReadPanelLoading">
        正在加载已读信息...
      </div>
      <div class="grid grid-cols-2 gap-4 px-4 pb-4" v-else>
        <div class="min-w-0 rounded-xl border border-slate-200/80 bg-slate-50/70 p-3 dark:border-slate-700/60 dark:bg-slate-800/40">
          <div class="mb-2 text-xs font-semibold text-slate-700 dark:text-slate-200">
            {{ readPanelReadItems.length }} 人已读
          </div>
          <div class="max-h-[360px] space-y-2 overflow-y-auto pr-1 thin-scrollbar">
            <div v-if="readPanelReadItems.length === 0" class="text-xs text-slate-400 dark:text-slate-500">
              暂无已读
            </div>
            <div v-for="item in readPanelReadItems" :key="`read-${item.userId}`" class="flex items-center gap-2">
              <img
                v-if="item.avatarUrl"
                :src="item.avatarUrl"
                :alt="item.userName"
                class="h-7 w-7 rounded-full object-cover"
              />
              <div
                v-else
                class="flex h-7 w-7 items-center justify-center rounded-full text-[11px] font-semibold text-white"
                :style="{ backgroundColor: getAvatarColor(item.userName || '') }"
              >
                {{ initials(item.userName || '') }}
              </div>
              <span class="text-xs text-slate-700 dark:text-slate-200">{{ item.userName }}</span>
            </div>
          </div>
        </div>

        <div class="min-w-0 rounded-xl border border-slate-200/80 bg-slate-50/70 p-3 dark:border-slate-700/60 dark:bg-slate-800/40">
          <div class="mb-2 text-xs font-semibold text-slate-700 dark:text-slate-200">
            {{ readPanelUnreadItems.length }} 人未读
          </div>
          <div class="max-h-[360px] space-y-2 overflow-y-auto pr-1 thin-scrollbar">
            <div v-if="readPanelUnreadItems.length === 0" class="text-xs text-slate-400 dark:text-slate-500">
              暂无未读
            </div>
            <div v-for="item in readPanelUnreadItems" :key="`unread-${item.userId}`" class="flex items-center gap-2">
              <img
                v-if="item.avatarUrl"
                :src="item.avatarUrl"
                :alt="item.userName"
                class="h-7 w-7 rounded-full object-cover"
              />
              <div
                v-else
                class="flex h-7 w-7 items-center justify-center rounded-full text-[11px] font-semibold text-white"
                :style="{ backgroundColor: getAvatarColor(item.userName || '') }"
              >
                {{ initials(item.userName || '') }}
              </div>
              <span class="text-xs text-slate-700 dark:text-slate-200">{{ item.userName }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from "vue";
import { ArrowDown, Menu, Paperclip, Reply, Search, Send, Smile, X } from "lucide-vue-next";
import type { Message, Channel, User } from "../types";
import {
  getChannelMembers,
  getMessageReadBy,
  markMessagesAsRead,
  type ChannelMemberItem,
  type MessageReadByItem,
} from "../api";
import { useToast } from "../composables/useToast";

/**
 * 组件对外接收的属性（props）
 * - activeChannelId：当前频道 ID，由外层 App 控制
 * - channels：频道列表
 * - messages：所有频道的消息数组
 * - draft：输入框当前文本，由 v-model:draft 双向绑定
 * - currentUserId：当前用户 ID
 */
interface Props {
  activeChannelId: string;
  channels: Channel[];
  messages: Message[];
  draft: string;
  currentUserId: string;
  typingUsers?: string[];
  hasMore?: boolean;
  isLoadingMore?: boolean;
}

// 通过 defineProps / defineEmits 声明 props 和事件
const props = defineProps<Props>();

const emit = defineEmits<{
  // 对应 v-model:draft 的更新事件
  "update:draft": [value: string];
  // 发送消息事件，由外层 App 负责真正“写入”数据
  send: [
    payload: {
      content: string;
      replyToMessageId?: string;
      replyTo?: Message["replyTo"];
    },
  ];
  // 打字状态事件（用于 WebSocket 推送）
  typing: [isTyping: boolean];
  // 切换频道事件（虽暂未使用，但预留接口）
  "update:activeChannelId": [id: string];
  // 移动端：请求打开侧边栏
  openMobileSidebar: [];
  // 上滑加载更多
  "load-more": [];
}>();

// 用于控制消息列表滚动到底部
const listRef = ref<HTMLDivElement | null>(null);
// textarea 引用，用于自动调整高度
const textareaRef = ref<HTMLTextAreaElement | null>(null);
// 记录上一次的 textarea 高度，用于判断是否需要调整滚动
let lastTextareaHeight = 0;
// 防抖定时器
let adjustScrollTimer: ReturnType<typeof setTimeout> | null = null;
let typingDebounceTimer: ReturnType<typeof setTimeout> | null = null;
let typingStopTimer: ReturnType<typeof setTimeout> | null = null;
let hasSentTyping = false;

// 当前频道对象
const currentChannel = computed(() =>
  props.channels.find((c) => c.id === props.activeChannelId)
);

// 只取出当前频道对应的消息，并按时间排序
const channelMessages = computed(() =>
  props.messages
    .filter((m) => m.channelId === props.activeChannelId)
    .slice()
    .sort((a, b) => a.createdAt.localeCompare(b.createdAt))
);

const locallyReadMessageIds = ref<Set<string>>(new Set());
const readByItemsCache = ref<Map<string, MessageReadByItem[]>>(new Map());
const readByLoading = ref<Set<string>>(new Set());
const membersCache = ref<Map<string, ChannelMemberItem[]>>(new Map());
const membersLoading = ref<Set<string>>(new Set());
const isReadPanelOpen = ref(false);
const readPanelMessage = ref<Message | null>(null);

const pendingReadIds = new Set<number>();
let flushReadTimer: ReturnType<typeof setTimeout> | null = null;
let intersectionObserver: IntersectionObserver | null = null;
const observedMessageIds = new Set<string>();
const isHydrating = ref(false);
let pendingInitialPosition = false;
let hydrationTimer: ReturnType<typeof setTimeout> | null = null;
let loadMoreCooldownTimer: ReturnType<typeof setTimeout> | null = null;
const pendingPrepend = ref<{ prevScrollHeight: number; prevScrollTop: number } | null>(null);
const newMessageCount = ref(0);
const replyToTarget = ref<Message | null>(null);
const highlightedMessageId = ref<string | null>(null);
const toast = useToast();

function firstLinePreview(content: string): string {
  const trimmed = (content || "").trim();
  if (!trimmed) return "";
  const first = trimmed.split("\n")[0] || "";
  return first.length > 80 ? `${first.slice(0, 80)}…` : first;
}

function startReply(msg: Message) {
  replyToTarget.value = msg;
  nextTick(() => textareaRef.value?.focus());
}

function cancelReply() {
  replyToTarget.value = null;
}

function jumpToMessage(messageId: string) {
  const container = listRef.value;
  if (!container) return;
  const selector = `[data-message-id="${messageId}"]`;
  const el = container.querySelector(selector) as HTMLElement | null;
  if (!el) {
    toast.info("未加载该消息", undefined, 1600);
    return;
  }
  el.scrollIntoView({ behavior: "smooth", block: "center" });
  highlightedMessageId.value = messageId;
  window.setTimeout(() => {
    if (highlightedMessageId.value === messageId) highlightedMessageId.value = null;
  }, 1600);
}

function isReadByMe(msg: Message): boolean {
  return Boolean(msg.isReadByMe) || locallyReadMessageIds.value.has(msg.id);
}

function totalOtherMembers(): number {
  const count = currentChannel.value?.memberCount ?? 0;
  return count > 0 ? Math.max(0, count - 1) : 0;
}

function readIndicatorText(msg: Message): string {
  const readCount = msg.readCount ?? 0;
  if (currentChannel.value?.type === "dm") {
    return readCount > 0 ? "已读" : "未读";
  }
  const total = totalOtherMembers();
  if (total > 0 && readCount >= total) return "全部已读";
  return `${readCount}人已读`;
}

async function ensureReadDetails(msg: Message) {
  const messageId = Number(msg.id);
  if (!Number.isFinite(messageId)) return;

  if (!readByItemsCache.value.has(msg.id) && !readByLoading.value.has(msg.id)) {
    readByLoading.value.add(msg.id);
    try {
      const res = await getMessageReadBy(messageId);
      readByItemsCache.value.set(msg.id, res.items || []);
    } catch {
      readByItemsCache.value.set(msg.id, []);
    } finally {
      readByLoading.value.delete(msg.id);
    }
  }

  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId)) return;
  const channelKey = String(channelId);
  if (!membersCache.value.has(channelKey) && !membersLoading.value.has(channelKey)) {
    membersLoading.value.add(channelKey);
    try {
      const res = await getChannelMembers(channelId);
      membersCache.value.set(channelKey, res.items || []);
    } catch {
      membersCache.value.set(channelKey, []);
    } finally {
      membersLoading.value.delete(channelKey);
    }
  }
}

async function openReadPanel(msg: Message) {
  if (!isMine(msg)) return;
  if (currentChannel.value?.type === "dm") return;
  readPanelMessage.value = msg;
  isReadPanelOpen.value = true;
  await ensureReadDetails(msg);
}

function closeReadPanel() {
  isReadPanelOpen.value = false;
  readPanelMessage.value = null;
}

const readPanelReadItems = computed(() => {
  const msg = readPanelMessage.value;
  if (!msg) return [];
  return readByItemsCache.value.get(msg.id) || [];
});

const readPanelUnreadItems = computed(() => {
  const msg = readPanelMessage.value;
  if (!msg) return [];
  const members = membersCache.value.get(props.activeChannelId) || [];
  const readIds = new Set(readPanelReadItems.value.map((i) => String(i.userId)));
  return members.filter((m) => String(m.userId) !== props.currentUserId && !readIds.has(String(m.userId)));
});

const isReadPanelLoading = computed(() => {
  const msg = readPanelMessage.value;
  if (!msg) return false;
  return readByLoading.value.has(msg.id) || membersLoading.value.has(props.activeChannelId);
});

function queueMarkRead(messageId: number) {
  pendingReadIds.add(messageId);
  if (flushReadTimer) return;
  flushReadTimer = setTimeout(flushMarkRead, 250);
}

async function flushMarkRead() {
  flushReadTimer = null;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId)) {
    pendingReadIds.clear();
    return;
  }

  const ids = Array.from(pendingReadIds);
  pendingReadIds.clear();

  if (ids.length === 0) return;

  try {
    await markMessagesAsRead(channelId, ids);
    ids.forEach((id) => locallyReadMessageIds.value.add(String(id)));
  } catch (e) {
    ids.forEach((id) => pendingReadIds.add(id));
  }
}

function setupIntersectionObserver(reset: boolean) {
  const container = listRef.value;
  if (!container) return;

  if (reset) {
    intersectionObserver?.disconnect();
    intersectionObserver = null;
    observedMessageIds.clear();
  }

  if (intersectionObserver) {
    // keep existing observer
  } else {
    intersectionObserver = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (!entry.isIntersecting) return;
          const el = entry.target as HTMLElement;
          const idStr = el.dataset.messageId;
          if (!idStr) return;

          const msg = channelMessages.value.find((m) => m.id === idStr);
          if (!msg) return;
          if (isMine(msg)) return;
          if (isReadByMe(msg)) return;

          const messageId = Number(idStr);
          if (!Number.isFinite(messageId)) return;

          queueMarkRead(messageId);
        });
      },
      {
        root: container,
        threshold: 0.2,
      }
    );
  }

  container.querySelectorAll<HTMLElement>("[data-message-id]").forEach((el) => {
    const id = el.dataset.messageId;
    if (!id) return;
    if (observedMessageIds.has(id)) return;
    observedMessageIds.add(id);
    intersectionObserver?.observe(el);
  });
}

function isListNearBottom(pixels = 80): boolean {
  const el = listRef.value;
  if (!el) return true;
  return el.scrollHeight - el.scrollTop - el.clientHeight < pixels;
}

function markLatestUnreadAsRead(max = 30) {
  const slice = channelMessages.value.slice(-max);
  slice.forEach((m) => {
    if (isMine(m)) return;
    if (isReadByMe(m)) return;
    const messageId = Number(m.id);
    if (!Number.isFinite(messageId)) return;
    queueMarkRead(messageId);
  });
}

// 滚动到底部
const scrollToBottom = (behavior: ScrollBehavior = "auto") => {
  const el = listRef.value;
  if (!el) return;

  requestAnimationFrame(() => {
    el.scrollTo({ top: el.scrollHeight, behavior });
  });
};

const scrollToBottomNow = () => {
  const el = listRef.value;
  if (!el) return;
  el.scrollTop = el.scrollHeight;
};

async function jumpToLatest() {
  newMessageCount.value = 0;
  scrollToBottom("smooth");
  await nextTick();
  setupIntersectionObserver(false);
  markLatestUnreadAsRead();
}

function onListScroll() {
  const el = listRef.value;
  if (!el) return;
  if (isHydrating.value) return;

  if (newMessageCount.value > 0 && isListNearBottom()) {
    newMessageCount.value = 0;
    markLatestUnreadAsRead();
  }

  const canLoadMore = Boolean(props.hasMore);
  const isLoading = Boolean(props.isLoadingMore);
  if (!canLoadMore || isLoading) return;

  if (loadMoreCooldownTimer) return;

  if (el.scrollTop <= 20) {
    pendingPrepend.value = {
      prevScrollHeight: el.scrollHeight,
      prevScrollTop: el.scrollTop,
    };
    emit("load-more");
    loadMoreCooldownTimer = setTimeout(() => {
      loadMoreCooldownTimer = null;
    }, 800);
  }
}

watch(
  () => [props.activeChannelId, channelMessages.value.length] as const,
  async ([channelId, len], prev) => {
    if (!channelId) return;

    const prevChannelId = prev?.[0];
    const prevLen = prev?.[1];
    const channelChanged = channelId !== prevChannelId;
    const hasNewMessages =
      typeof prevLen === "number" && len > prevLen && !channelChanged;
    const nearBottomBeforeUpdate = hasNewMessages ? isListNearBottom() : true;
    const delta = hasNewMessages && typeof prevLen === "number" ? len - prevLen : 0;

    await nextTick();

    if (channelChanged) {
      newMessageCount.value = 0;
      replyToTarget.value = null;
      pendingInitialPosition = true;
      isHydrating.value = true;
      if (hydrationTimer) clearTimeout(hydrationTimer);
      hydrationTimer = setTimeout(() => {
        pendingInitialPosition = false;
        isHydrating.value = false;
        hydrationTimer = null;
      }, 1200);

      scrollToBottom("auto");
      await nextTick();
      setupIntersectionObserver(true);
      if (len > 0) {
        markLatestUnreadAsRead();
        pendingInitialPosition = false;
        isHydrating.value = false;
        if (hydrationTimer) clearTimeout(hydrationTimer);
        hydrationTimer = null;
      }
      return;
    }

    if (hasNewMessages) {
      if (pendingPrepend.value && listRef.value) {
        const { prevScrollHeight, prevScrollTop } = pendingPrepend.value;
        pendingPrepend.value = null;

        await nextTick();
        const el = listRef.value;
        if (el) {
          const delta = el.scrollHeight - prevScrollHeight;
          el.scrollTop = prevScrollTop + delta;
        }

        await nextTick();
        setupIntersectionObserver(false);
        return;
      }

      if (pendingInitialPosition) {
        newMessageCount.value = 0;
        scrollToBottom("auto");
        await nextTick();
        setupIntersectionObserver(false);
        markLatestUnreadAsRead();
        pendingInitialPosition = false;
        isHydrating.value = false;
        if (hydrationTimer) clearTimeout(hydrationTimer);
        hydrationTimer = null;
        return;
      }

      const shouldAutoScroll = nearBottomBeforeUpdate;
      if (shouldAutoScroll) {
        newMessageCount.value = 0;
        scrollToBottom("smooth");
      } else if (delta > 0) {
        const tail = channelMessages.value.slice(-delta);
        const inc = tail.filter((m) => !isMine(m)).length;
        if (inc > 0) newMessageCount.value += inc;
      }
      await nextTick();
      setupIntersectionObserver(false);
      if (shouldAutoScroll) {
        markLatestUnreadAsRead(5);
      }
      return;
    }

    await nextTick();
    setupIntersectionObserver(false);
  },
  { immediate: true }
);

// 工具函数：优先用 authorId，其次回退到 author.id
const getAuthorId = (msg: Message) => {
  if (msg.authorId) return msg.authorId;
  const author = (msg as Message & { author?: { id?: string | number } }).author;
  if (author && author.id != null) return String(author.id);
  return "";
};

// 工具函数：判断是不是“我”的消息
const isMine = (msg: Message) =>
  getAuthorId(msg) === props.currentUserId || msg.isMine;

// 工具函数：把人名转成缩写，例如 "Alex Chen" => "AC"
const initials = (name: string) =>
  name
    .split(" ")
    .map((n) => n[0])
    .join("");

// 工具函数：根据名字生成头像颜色
function getAvatarColor(name: string): string {
  const colors = [
    "#38bdf8", // sky-400
    "#34d399", // emerald-400
    "#fbbf24", // amber-400
    "#fb7185", // rose-400
    "#a78bfa", // violet-400
    "#60a5fa", // blue-400
    "#f472b6", // pink-400
  ];
  if (!name) return colors[0];
  const index = name.charCodeAt(0) % colors.length;
  return colors[index];
}

// 工具函数：从消息中提取作者信息（API 返回的消息已包含 author）
const authorOf = (msg: Message): User | null => {
  if ((msg as any).author) {
    const author = (msg as any).author;
    const name = author.name || "";
    return {
      id: String(author.id),
      name,
      avatarColor: getAvatarColor(name),
      avatarUrl: author.avatarUrl,
      title: author.title,
      status: author.status?.toLowerCase() || "online",
    };
  }
  return null;
};

// 工具函数：格式化为"小时:分钟"
const formatTime = (iso: string) =>
  new Date(iso).toLocaleTimeString("zh-CN", {
    hour: "2-digit",
    minute: "2-digit"
  });

onBeforeUnmount(() => {
  intersectionObserver?.disconnect();
  intersectionObserver = null;
  if (flushReadTimer) clearTimeout(flushReadTimer);
  if (typingDebounceTimer) clearTimeout(typingDebounceTimer);
  if (typingStopTimer) clearTimeout(typingStopTimer);
  if (hydrationTimer) clearTimeout(hydrationTimer);
  if (loadMoreCooldownTimer) clearTimeout(loadMoreCooldownTimer);
});

// 判断两条消息是否是“同一个人连续发送”
const isContinuation = (msg: Message, index: number) => {
  const prev = channelMessages.value[index - 1];
  if (!prev) return false;
  return (
    getAuthorId(prev) === getAuthorId(msg) &&
    prev.channelId === msg.channelId
  );
};

// 控制单条消息的左右对齐和上下间距
const messageAlignClass = (msg: Message, index: number) => {
  const base = isMine(msg) ? "justify-end" : "justify-start";
  const prev = channelMessages.value[index - 1];

  // 第一条消息给一个稍微小一点的 margin-top
  if (!prev) return `${base} mt-4`;

  // 同一个人连续发，行距小；不同人之间行距更大
  const gap = getAuthorId(prev) === getAuthorId(msg) ? "mt-2" : "mt-6";
  return `${base} ${gap}`;
};

// 判断是否要在当前消息前插入“Today”分割线
const isSameDay = (a: string, b: string) => {
  const da = new Date(a);
  const db = new Date(b);
  return (
    da.getFullYear() === db.getFullYear() &&
    da.getMonth() === db.getMonth() &&
    da.getDate() === db.getDate()
  );
};

const isToday = (iso: string) => {
  const d = new Date(iso);
  const t = new Date();
  return (
    d.getFullYear() === t.getFullYear() &&
    d.getMonth() === t.getMonth() &&
    d.getDate() === t.getDate()
  );
};

const showTodayDivider = (msg: Message, index: number) => {
  if (!isToday(msg.createdAt)) return false;
  const prev = channelMessages.value[index - 1];
  if (!prev) return true;
  return !isSameDay(prev.createdAt, msg.createdAt);
};

// 输入框的 placeholder 文案
const placeholderText = computed(() => {
  if (!currentChannel.value) return "输入消息…";
  return currentChannel.value.type === "text"
    ? `在 #${currentChannel.value.name} 中发送消息`
    : `发送消息给 ${currentChannel.value.name}`;
});

// 把原生 input 事件转成 v-model 更新
const onInput = (event: Event) => {
  const target = event.target as HTMLTextAreaElement;
  emit("update:draft", target.value);

  const hasText = target.value.trim().length > 0;
  if (hasText) {
    if (typingDebounceTimer) clearTimeout(typingDebounceTimer);
    typingDebounceTimer = setTimeout(() => {
      if (!hasSentTyping) {
        emit("typing", true);
        hasSentTyping = true;
      }
    }, 500);

    if (typingStopTimer) clearTimeout(typingStopTimer);
    typingStopTimer = setTimeout(() => {
      if (hasSentTyping) {
        emit("typing", false);
        hasSentTyping = false;
      }
    }, 3000);
  } else {
    if (typingDebounceTimer) clearTimeout(typingDebounceTimer);
    if (typingStopTimer) clearTimeout(typingStopTimer);
    if (hasSentTyping) {
      emit("typing", false);
      hasSentTyping = false;
    }
  }
  
  // 自动调整 textarea 高度
  if (textareaRef.value) {
    textareaRef.value.style.height = "auto";
    const newHeight = Math.min(textareaRef.value.scrollHeight, 128);
    textareaRef.value.style.height = `${newHeight}px`;
    
    // 只在高度实际变化时才调整滚动位置，并使用防抖避免频繁调整
    if (newHeight !== lastTextareaHeight) {
      lastTextareaHeight = newHeight;
      // 清除之前的定时器
      if (adjustScrollTimer) {
        clearTimeout(adjustScrollTimer);
      }
      // 使用防抖，延迟调整滚动位置
      adjustScrollTimer = setTimeout(() => {
        adjustScrollPosition();
      }, 50);
    }
  }
};

// 调整消息列表滚动位置，避免被输入框遮挡
const adjustScrollPosition = () => {
  if (listRef.value) {
    // 只在用户已经滚动到底部附近时才调整，避免干扰用户查看历史消息
    const { scrollTop, scrollHeight, clientHeight } = listRef.value;
    const isNearBottom = scrollHeight - scrollTop - clientHeight < 100; // 距离底部小于 100px 时认为在底部
    
    if (isNearBottom) {
      // 使用 requestAnimationFrame 确保在布局更新后调整
      requestAnimationFrame(() => {
        if (listRef.value) {
          listRef.value.scrollTop = listRef.value.scrollHeight;
        }
      });
    }
  }
};

// 处理键盘事件：Shift+Enter 换行，Enter 发送
const onKeyDown = (event: KeyboardEvent) => {
  if (event.key === "Enter" && !event.shiftKey) {
    event.preventDefault();
    submit();
  }
};

// 点击发送按钮或按回车时调用
const submit = () => {
  const value = props.draft.trim();
  if (!value) return;
  // 发送消息时，无论用户当前在看哪里，都应跳到最新位置看到自己发出的消息。
  newMessageCount.value = 0;
  scrollToBottomNow();
  const target = replyToTarget.value;
  emit("send", {
    content: value,
    replyToMessageId: target ? target.id : undefined,
    replyTo: target
      ? {
          id: target.id,
          authorName: authorOf(target)?.name,
          contentPreview: firstLinePreview(target.content),
          deleted: false,
        }
      : null,
  });
  emit("update:draft", "");
  replyToTarget.value = null;

  if (typingDebounceTimer) clearTimeout(typingDebounceTimer);
  if (typingStopTimer) clearTimeout(typingStopTimer);
  if (hasSentTyping) {
    emit("typing", false);
    hasSentTyping = false;
  }
  
  // 重置 textarea 高度
  if (textareaRef.value) {
    textareaRef.value.style.height = "auto";
  }
};
</script>
