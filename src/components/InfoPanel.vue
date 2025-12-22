<template>
  <aside
    class="panel-shell h-full flex-col border-l border-[#e3efd4] bg-[#f7fbf3] transition-[width] duration-200 ease-out"
    :class="wrapperClass"
    :style="{ width: isCollapsed ? '64px' : '320px' }"
  >
    <!-- 收起态：窄条导航 -->
    <div v-if="isCollapsed" class="flex h-full flex-col items-center px-2 py-3">
      <button
        type="button"
        class="mt-2 flex h-10 w-10 items-center justify-center rounded-2xl border border-emerald-200 bg-white text-emerald-700 hover:bg-emerald-50"
        aria-label="展开信息栏"
        title="展开"
        @click="toggleCollapsed(false)"
      >
        <PhCaretLeft class="h-5 w-5" />
      </button>
    </div>

    <!-- 展开态：内容面板 -->
    <div v-else class="flex h-full flex-col px-3 py-3">
      <div class="mb-3 flex items-center justify-between">
        <div class="min-w-0">
          <div class="text-xs font-semibold uppercase tracking-wide text-emerald-700">
            信息栏
          </div>
          <div class="mt-1 flex items-center gap-2 text-[11px] text-slate-500">
            <span class="chip-shell inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-white px-2 py-0.5 text-emerald-700">
              <span class="h-1.5 w-1.5 rounded-full bg-emerald-500"></span>
              在线 {{ onlineUsers.length }}
            </span>
          </div>
        </div>
        <button
          type="button"
          class="flex h-9 w-9 items-center justify-center rounded-full border border-emerald-200 bg-white text-emerald-700 hover:bg-emerald-50"
          aria-label="收起信息栏"
          title="收起"
          @click="toggleCollapsed(true)"
        >
          <PhCaretRight class="h-4 w-4" />
        </button>
      </div>

      <div ref="scrollRef" class="thin-scrollbar flex-1 overflow-y-auto space-y-3 pr-1">
        <!-- 邀请码管理（仅房主/管理员可见） -->
        <section
          v-if="canManageInvites && activeChannelId"
          class="panel-card rounded-2xl border border-emerald-100 bg-white p-3"
        >
          <InviteCodeManagement :channel-id="activeChannelId" />
        </section>

        <!-- 顶部：频道介绍 -->
        <section class="panel-card rounded-2xl border border-emerald-100 bg-white p-3">
          <div class="mb-2 flex items-start justify-between gap-2">
            <div class="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
              <PhInfo class="h-4 w-4" />
            </div>
            <div class="min-w-0">
              <div class="text-xs font-semibold text-slate-900">频道介绍</div>
              <div class="text-[10px] text-slate-500">创建时间 {{ createdDate }}</div>
            </div>
            <button
              v-if="canEditTopic"
              type="button"
              class="ml-auto flex h-8 w-8 items-center justify-center rounded-xl border border-emerald-100 bg-white text-emerald-700 hover:bg-emerald-50"
              aria-label="编辑介绍"
              title="编辑"
              @click="openEdit"
            >
              <PhPencilSimple class="h-4 w-4" />
            </button>
          </div>
          <div v-if="isEditing" class="space-y-2">
            <textarea
              v-model="draftTopic"
              rows="4"
              placeholder="写一点频道介绍（支持多行）…"
              class="w-full resize-none rounded-2xl border border-emerald-100 bg-white px-3 py-2 text-xs leading-relaxed text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-200"
            />
            <div class="flex items-center justify-between">
              <div v-if="saveError" class="text-[11px] text-rose-600">{{ saveError }}</div>
              <div class="ml-auto flex items-center gap-2">
                <button
                  type="button"
                  class="h-8 rounded-xl border border-slate-200 bg-white px-3 text-[11px] font-semibold text-slate-700 hover:bg-slate-50"
                  :disabled="saving"
                  @click="cancelEdit"
                >
                  取消
                </button>
                <button
                  type="button"
                  class="h-8 rounded-xl bg-emerald-600 px-3 text-[11px] font-semibold text-white hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
                  :disabled="saving"
                  @click="saveTopic"
                >
                  {{ saving ? "保存中…" : "保存" }}
                </button>
              </div>
            </div>
          </div>
          <p v-else class="text-xs leading-relaxed text-slate-700 whitespace-pre-line">
            {{ displayTopic }}
          </p>

          <!-- 公共频道：置顶通知（合并到“频道介绍”里，避免重复分区） -->
          <div v-if="isPublicTextChannel" class="mt-3 border-t border-emerald-100 pt-3">
            <div class="mb-2 flex items-center justify-between">
              <div class="flex items-center gap-2">
                <div class="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                  <PhChatCircleText class="h-4 w-4" />
                </div>
                <div class="text-xs font-semibold text-slate-900">置顶通知</div>
              </div>
              <div class="text-[11px] text-slate-500">{{ announcements.length }} 条</div>
            </div>

            <div v-if="announcementsLoading" class="text-xs text-slate-500 dark:text-slate-400">加载中…</div>
            <div
              v-else-if="announcements.length === 0"
              class="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-400"
            >
              暂无置顶通知
            </div>
            <div v-else class="space-y-2">
              <div
                v-for="a in announcements.slice(0, 3)"
                :key="`ann-${a.id}`"
                class="flex items-start gap-2 rounded-2xl border border-emerald-100 bg-white px-3 py-2 dark:border-[#232832] dark:bg-[#0f1115]"
              >
                <button
                  type="button"
                  class="min-w-0 flex-1 text-left hover:text-slate-900 dark:hover:text-slate-100"
                  @click="toggleAnnouncement(a.id)"
                >
                  <div class="flex items-center justify-between gap-2">
                    <span class="inline-flex items-center rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-semibold text-slate-600 dark:bg-[#1a1f29] dark:text-slate-200">
                      置顶
                    </span>
                    <div class="text-[11px] text-slate-500 dark:text-slate-400">{{ formatTime(a.createdAt) }}</div>
                  </div>
                  <div class="mt-2 text-xs leading-relaxed text-slate-700 dark:text-slate-200 whitespace-pre-line">
                    {{ expandedAnnouncementId === a.id ? a.content : firstLinePreview(a.content) }}
                  </div>
                </button>
                <button
                  v-if="props.isAdmin"
                  type="button"
                  class="mt-0.5 inline-flex h-8 w-8 flex-none items-center justify-center rounded-xl border border-emerald-100 bg-white text-slate-500 hover:bg-emerald-50 hover:text-slate-700 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-300 dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                  title="删除置顶通知"
                  aria-label="删除置顶通知"
                  @click.stop="deleteAnnouncement(a.id)"
                >
                  <PhTrash class="h-4 w-4" />
                </button>
              </div>
            </div>
            <div v-if="announcementsError" class="mt-2 text-xs text-rose-600">{{ announcementsError }}</div>
          </div>
        </section>

        <!-- 在线成员 -->
        <section class="panel-card rounded-2xl border border-emerald-100 bg-white p-3">
          <div class="mb-2 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <div class="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                <PhUsers class="h-4 w-4" />
              </div>
              <div class="text-xs font-semibold text-slate-900">在线成员</div>
            </div>
            <div class="text-[11px] text-slate-500">{{ onlineUsers.length }} 人</div>
          </div>
          <div class="max-h-72 space-y-1 overflow-y-auto pr-1 thin-scrollbar">
            <div
              v-for="u in onlineUsers"
              :key="u.id"
              class="hover-card flex items-center justify-between rounded-xl px-2 py-2 text-xs hover:bg-emerald-50"
            >
              <div class="flex min-w-0 items-center gap-2">
                <img
                  :src="getUserAvatarSrc(u, 64)"
                  :alt="u.name"
                  class="h-8 w-8 rounded-full border border-emerald-100 object-cover"
                />
                <div class="min-w-0">
                  <div class="truncate font-medium text-slate-900">{{ u.name }}</div>
                  <div class="mt-0.5 truncate text-[10px] text-slate-500">
                    {{ u.title ?? "成员" }}
                  </div>
                </div>
              </div>
              <span class="h-2.5 w-2.5 rounded-full" :class="statusColor(u.status)" />
            </div>
            <div
              v-if="!membersLoading && onlineUsers.length === 0"
              class="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-400"
            >
              暂无在线成员
            </div>
            <div
              v-if="membersError"
              class="rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-600"
            >
              {{ membersError }}
            </div>
          </div>
        </section>
      </div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import {
  PhCaretLeft,
  PhCaretRight,
  PhChatCircleText,
  PhInfo,
  PhPencilSimple,
  PhTrash,
  PhUsers,
} from "@phosphor-icons/vue";
import { deletePublicChannelAnnouncement, getChannelMembers, getPinnedMessages, updateChannelTopic } from "../api";
import type { Channel, User } from "../types";
import InviteCodeManagement from "./InviteCodeManagement.vue";
import { getUserAvatarSrc } from "../utils/avatar";
import { useToast } from "../composables/useToast";
import { useWebSocket } from "../composables/useWebSocket";

interface Props {
  wrapperClass?: string;
  activeChannelId?: string;
  canManageInvites?: boolean;
  channels?: Channel[];
  currentUserId?: string;
  isAdmin?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  activeChannelId: "",
  canManageInvites: false,
  channels: () => [],
  currentUserId: "",
  isAdmin: false,
});

const emit = defineEmits<{
  "channel-topic-updated": [payload: { channelId: string; topic: string }];
}>();

const isCollapsed = ref(true);
const scrollRef = ref<HTMLDivElement | null>(null);
const COLLAPSE_KEY = "infoPanelCollapsed";
const ws = useWebSocket();
let presenceSubscribed = false;
let activeChannelSubscribedDest = "";

function toggleCollapsed(next: boolean) {
  isCollapsed.value = next;
}

const currentChannel = computed(() =>
  props.channels.find((c) => c.id === props.activeChannelId)
);

const isPublicTextChannel = computed(() => {
  const c = currentChannel.value;
  if (!c) return false;
  const v = String(c.visibility || "").toUpperCase();
  return v === "PUBLIC" && String(c.type || "").toLowerCase() === "text";
});

const membersLoading = ref(false);
const membersError = ref("");
const members = ref<User[]>([]);
const toast = useToast();

const onlineUsers = computed(() =>
  members.value.filter((u) => u.status !== "offline")
);

async function loadMembers() {
  membersError.value = "";
  members.value = [];
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) return;
  membersLoading.value = true;
  try {
    const res = await getChannelMembers(channelId);
    members.value = (res.items || []).map((m) => {
      const status = String(m.status || "OFFLINE").toLowerCase();
      return {
        id: String(m.userId),
        name: String(m.userName || ""),
        avatarColor: "#34d399",
        avatarUrl: m.avatarUrl || undefined,
        avatarSeed: m.avatarSeed || undefined,
        title: m.title || undefined,
        status: (status === "online" || status === "idle" || status === "dnd" ? status : "offline") as any,
      } satisfies User;
    });
  } catch (e) {
    membersError.value = e instanceof Error ? e.message : String(e);
  } finally {
    membersLoading.value = false;
  }
}

const createdDate = computed(() =>
  new Date(currentChannel.value?.createdAt || Date.now()).toLocaleDateString("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit"
  })
);

const statusColor = (status: string) => {
  if (status === "online") return "bg-emerald-400";
  if (status === "idle") return "bg-amber-400";
  if (status === "dnd") return "bg-rose-500";
  return "bg-slate-500";
};

const authorName = (id: string) => members.value.find((u) => u.id === id)?.name ?? "未知";

const wrapperClass = computed(() => props.wrapperClass);

const displayTopic = computed(() => {
  const t = (currentChannel.value?.topic || "").trim();
  return t || "这里可以写频道介绍、规则、链接等（仅管理员/房主可编辑）。";
});

function firstLinePreview(content: string): string {
  const trimmed = (content || "").trim();
  if (!trimmed) return "（空）";
  const first = trimmed.split("\n")[0] || "";
  return first.length > 36 ? `${first.slice(0, 36)}…` : first;
}

function formatTime(iso: string): string {
  return new Date(iso).toLocaleTimeString("zh-CN", { hour: "2-digit", minute: "2-digit" });
}

const canEditTopic = computed(() => {
  const c = currentChannel.value;
  if (!c) return false;
  if ((c.type || "").toLowerCase() !== "text") return false;
  const v = (c.visibility || "").toUpperCase();
  if (v === "PUBLIC") return Boolean(props.isAdmin);
  const role = String(c.myRole || "").toUpperCase();
  return role === "OWNER" || role === "ADMIN";
});

const isEditing = ref(false);
const draftTopic = ref("");
const saving = ref(false);
const saveError = ref("");

function openEdit() {
  saveError.value = "";
  draftTopic.value = currentChannel.value?.topic || "";
  isEditing.value = true;
}

function cancelEdit() {
  isEditing.value = false;
  saveError.value = "";
}

async function saveTopic() {
  saveError.value = "";
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) return;
  saving.value = true;
  try {
    const topic = draftTopic.value.trim();
    const updated = await updateChannelTopic(channelId, topic);
    isEditing.value = false;
    emit("channel-topic-updated", { channelId: String(updated.id), topic: updated.topic || "" });
  } catch (e) {
    saveError.value = e instanceof Error ? e.message : String(e);
  } finally {
    saving.value = false;
  }
}

type AnnouncementItem = { id: string; content: string; createdAt: string };
const announcementsLoading = ref(false);
const announcementsError = ref("");
const announcements = ref<AnnouncementItem[]>([]);
const expandedAnnouncementId = ref<string>("");

async function loadAnnouncements() {
  announcementsError.value = "";
  announcements.value = [];
  expandedAnnouncementId.value = "";
  if (!isPublicTextChannel.value) return;
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) return;
  announcementsLoading.value = true;
  try {
    const res = await getPinnedMessages(channelId);
    const items = (res.items || [])
      .filter((m: any) => Boolean(m?.announcement))
      .map((m: any) => ({
        id: String(m.id),
        content: String(m.content || ""),
        createdAt: String(m.createdAt || new Date().toISOString()),
      }));
    items.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    announcements.value = items;
  } catch (e) {
    announcementsError.value = e instanceof Error ? e.message : String(e);
  } finally {
    announcementsLoading.value = false;
  }
}

function toggleAnnouncement(id: string) {
  expandedAnnouncementId.value = expandedAnnouncementId.value === id ? "" : id;
}

async function deleteAnnouncement(id: string) {
  if (!props.isAdmin) return;
  const channelId = Number(props.activeChannelId);
  const messageId = Number(id);
  if (!Number.isFinite(channelId) || channelId <= 0 || !Number.isFinite(messageId) || messageId <= 0) return;
  const ok = window.confirm("确定删除这条置顶通知吗？删除后不可恢复。");
  if (!ok) return;
  try {
    await deletePublicChannelAnnouncement(channelId, messageId);
    await loadAnnouncements();
  } catch (e) {
    toast.error("删除失败", e instanceof Error ? e.message : String(e));
  }
}

type PresenceEvent = { userId: number | string; status: string };

function applyPresenceUpdate(event: PresenceEvent) {
  const id = String(event?.userId ?? "");
  if (!id) return;
  const status = String(event?.status ?? "").toLowerCase();
  if (!status) return;
  members.value = members.value.map((u) => (u.id === id ? { ...u, status: status as any } : u));
}

type ChannelEvent = { id?: number; channelId?: number; pinned?: boolean; announcement?: boolean };

onMounted(() => {
  try {
    const stored = localStorage.getItem(COLLAPSE_KEY);
    if (stored != null) isCollapsed.value = stored === "1";
  } catch {
    // ignore
  }

  const token = localStorage.getItem("token");
  if (token) {
    ws.connect(token).then(() => {
      if (!presenceSubscribed) {
        ws.subscribe<PresenceEvent>("/topic/presence", (e) => applyPresenceUpdate(e));
        presenceSubscribed = true;
      }
    }).catch(() => {
      // ignore
    });
  }
});

onBeforeUnmount(() => {
  if (presenceSubscribed) {
    ws.unsubscribe("/topic/presence");
    presenceSubscribed = false;
  }
  if (activeChannelSubscribedDest) {
    ws.unsubscribe(activeChannelSubscribedDest);
    activeChannelSubscribedDest = "";
  }
});

watch(isCollapsed, (v) => {
  try {
    localStorage.setItem(COLLAPSE_KEY, v ? "1" : "0");
  } catch {
    // ignore
  }
});

watch(
  () => props.activeChannelId,
  () => {
    isEditing.value = false;
    saveError.value = "";
    loadMembers();
    loadAnnouncements();

    // Refresh announcements in real-time when pinned announcements are pushed.
    const channelId = Number(props.activeChannelId);
    const token = localStorage.getItem("token");
    if (token && Number.isFinite(channelId)) {
      ws.connect(token)
        .then(() => {
          if (activeChannelSubscribedDest) ws.unsubscribe(activeChannelSubscribedDest);
          activeChannelSubscribedDest = `/topic/channel/${channelId}`;
          ws.subscribe<ChannelEvent>(activeChannelSubscribedDest, (e) => {
            if (e && (e.announcement || e.pinned)) loadAnnouncements();
          });
        })
        .catch(() => {
          // ignore
        });
    }
  },
  { immediate: true }
);
</script>
