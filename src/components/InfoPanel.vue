<template>
  <aside
    class="h-full w-[240px] flex-col border-l border-border/70 bg-panel dark:bg-slate-900 dark:border-slate-700/50 px-3 py-3"
    :class="wrapperClass"
  >
    <div class="thin-scrollbar flex-1 overflow-y-auto">
      <!-- 邀请码管理（仅房主/管理员可见） -->
      <section v-if="canManageInvites && activeChannelId" class="mb-4">
        <InviteCodeManagement :channel-id="activeChannelId" />
      </section>

      <div v-if="canManageInvites && activeChannelId" class="mb-3" />

      <!-- 顶部：群组简介（关于这个聊天室的说明文字） -->
      <section
        class="mb-4 rounded-lg bg-white dark:bg-slate-800 p-3 shadow-sm border border-border/60 dark:border-slate-700/50"
      >
        <h2
          class="mb-1.5 text-xs font-semibold uppercase tracking-wide text-slate-400 dark:text-slate-500"
        >
          关于
        </h2>
        <p class="text-xs text-slate-700 dark:text-slate-300 leading-relaxed">
          {{ groupInfo.description }}
        </p>
        <p class="mt-2 text-[10px] text-slate-500 dark:text-slate-400">
          创建时间
          {{ createdDate }}
        </p>
      </section>

      <div class="mb-3" />

      <!-- 中部：在线成员列表（单独滚动区域） -->
      <section class="mb-4">
        <div class="mb-2 flex items-center justify-between">
          <h3
            class="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400"
          >
            在线 — {{ onlineUsers.length }}
          </h3>
        </div>
        <div class="min-h-40 max-h-80 overflow-y-auto space-y-1 thin-scrollbar pr-1">
          <div
            v-for="u in onlineUsers"
            :key="u.id"
            class="flex items-center justify-between rounded-md px-2 py-1.5 text-xs hover:bg-slate-50 dark:hover:bg-slate-800"
          >
            <div class="flex items-center gap-1.5">
              <img
                v-if="u.avatarUrl"
                :src="u.avatarUrl"
                :alt="u.name"
                class="h-6 w-6 rounded-full border border-slate-200 object-cover"
              />
              <span
                v-else
                class="h-6 w-6 rounded-full border border-slate-200"
                :style="{ backgroundColor: u.avatarColor }"
              />
              <div class="flex flex-col">
                <span class="leading-none font-medium text-slate-900 dark:text-slate-100">
                  {{ u.name }}
                </span>
                <span class="mt-0.5 text-[10px] text-slate-500 dark:text-slate-400 line-clamp-1">
                  {{ u.title ?? "成员" }}
                </span>
              </div>
            </div>
            <span
              class="h-3 w-3 rounded-full"
              :class="statusColor(u.status)"
            />
          </div>
        </div>
      </section>

      <div class="mb-3" />

      <!-- 底部：多媒体与文件列表 -->
      <section>
        <button
          class="flex h-7 w-full items-center justify-between text-left text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-100"
          @click="mediaOpen = !mediaOpen"
        >
          <span>多媒体与文件</span>
          <span class="text-[10px] text-slate-500">
            {{ mediaFiles.length }} 个条目
          </span>
        </button>
        <div v-if="mediaOpen" class="mt-1 space-y-1.5">
            <div
              v-for="file in mediaFiles"
              :key="file.id"
              class="flex items-center gap-2 rounded-md border border-border/60 dark:border-slate-700/50 bg-white dark:bg-slate-800 px-2 py-1.5 text-[11px]"
            >
              <div
                class="flex h-7 w-7 items-center justify-center rounded-md bg-slate-100 dark:bg-slate-700"
              >
              <FileImage v-if="file.type === 'image'" class="h-4 w-4 text-sky-400" />
              <FileVideo2 v-else-if="file.type === 'video'" class="h-4 w-4 text-violet-400" />
              <FileText v-else class="h-4 w-4 text-emerald-400" />
            </div>
            <div class="flex min-w-0 flex-1 flex-col">
              <span class="truncate text-slate-900 dark:text-slate-100">
                {{ file.name }}
              </span>
              <span class="text-[10px] text-slate-500 dark:text-slate-400">
                {{ file.size }} • {{ authorName(file.authorId) }}
              </span>
            </div>
          </div>
        </div>
      </section>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { computed, ref } from "vue";
import { FileImage, FileText, FileVideo2 } from "lucide-vue-next";
import { currentUserId, groupInfo, mediaFiles, users } from "../mock-data";
import InviteCodeManagement from "./InviteCodeManagement.vue";

interface Props {
  wrapperClass?: string;
  activeChannelId?: string;
  canManageInvites?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  activeChannelId: "",
  canManageInvites: false,
});

const mediaOpen = ref(true);

const onlineUsers = computed(() =>
  users.filter((u) => u.status === "online" || u.id === currentUserId)
);

const createdDate = computed(() =>
  new Date(groupInfo.createdAt).toLocaleDateString("zh-CN", {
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

const authorName = (id: string) => users.find((u) => u.id === id)?.name ?? "未知";

const wrapperClass = computed(() => props.wrapperClass);
</script>

