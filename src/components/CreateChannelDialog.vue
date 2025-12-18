<template>
  <div v-if="visible" class="fixed inset-0 z-50 flex items-center justify-center p-4">
    <div class="absolute inset-0 bg-black/60" @click="emit('close')" />

    <div class="relative w-full max-w-lg rounded-2xl bg-white p-5 shadow-xl dark:bg-slate-800">
      <div class="mb-4 flex items-center justify-between">
        <div class="text-sm font-semibold text-slate-900 dark:text-slate-100">
          {{ title }}
        </div>
        <button
          type="button"
          class="rounded-md px-2 py-1 text-xs text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-700"
          @click="emit('close')"
        >
          关闭
        </button>
      </div>

      <div v-if="mode === 'public' && !isAdmin" class="rounded-lg bg-rose-50 p-3 text-sm text-rose-700">
        只有管理员可以创建公共频道。
      </div>

      <form v-else class="space-y-4" @submit.prevent="submit">
        <div v-if="mode === 'public' || mode === 'private'">
          <label class="mb-1 block text-xs font-medium text-slate-600 dark:text-slate-300">名称</label>
          <input
            v-model="name"
            type="text"
            :placeholder="mode === 'private' ? '可选，留空自动生成' : '例如：general'"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/40 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100 dark:placeholder:text-slate-400"
          />
        </div>

        <div v-if="mode === 'public' || mode === 'private'">
          <label class="mb-1 block text-xs font-medium text-slate-600 dark:text-slate-300">话题</label>
          <input
            v-model="topic"
            type="text"
            placeholder="可选"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/40 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100 dark:placeholder:text-slate-400"
          />
        </div>

        <div v-if="mode === 'private' || mode === 'dm'">
          <label class="mb-1 block text-xs font-medium text-slate-600 dark:text-slate-300">
            {{ mode === "dm" ? "选择一个用户" : "邀请成员（可选）" }}
          </label>

          <input
            v-model="query"
            type="text"
            placeholder="输入姓名或邮箱搜索…"
            class="w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400/40 dark:border-slate-600 dark:bg-slate-700 dark:text-slate-100 dark:placeholder:text-slate-400"
            @input="onQueryChange"
          />

          <div class="mt-2 max-h-56 overflow-y-auto rounded-lg border border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-900/30">
            <div v-if="isSearching" class="p-3 text-xs text-slate-500 dark:text-slate-400">搜索中…</div>
            <div v-else-if="results.length === 0" class="p-3 text-xs text-slate-500 dark:text-slate-400">暂无结果</div>
            <button
              v-for="u in results"
              :key="u.id"
              type="button"
              class="flex w-full items-center gap-3 px-3 py-2 text-left hover:bg-slate-50 dark:hover:bg-slate-800/60"
              @click="toggleSelect(u)"
            >
              <div class="flex min-w-0 flex-1 flex-col">
                <div class="truncate text-sm text-slate-900 dark:text-slate-100">{{ u.name }}</div>
                <div class="truncate text-xs text-slate-500 dark:text-slate-400">{{ u.email }}</div>
              </div>
              <div class="text-xs text-slate-500 dark:text-slate-400">
                <span v-if="isSelected(u.id)">已选</span>
                <span v-else>选择</span>
              </div>
            </button>
          </div>

          <div v-if="mode === 'private' && selectedUsers.length" class="mt-2 flex flex-wrap gap-2">
            <span
              v-for="u in selectedUsers"
              :key="u.id"
              class="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-1 text-xs text-emerald-700 dark:bg-emerald-900/20 dark:text-emerald-300"
            >
              <span class="max-w-[140px] truncate">{{ u.name }}</span>
              <button type="button" class="opacity-80 hover:opacity-100" @click="removeSelected(u.id)">✕</button>
            </span>
          </div>

          <div v-if="mode === 'dm' && dmPeer" class="mt-2 text-xs text-slate-600 dark:text-slate-300">
            已选择：{{ dmPeer.name }}（{{ dmPeer.email }}）
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 pt-2">
          <button
            type="button"
            class="rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-700 hover:bg-slate-50 dark:border-slate-600 dark:text-slate-200 dark:hover:bg-slate-700"
            @click="emit('close')"
          >
            取消
          </button>
          <button
            type="submit"
            class="rounded-lg bg-emerald-500 px-3 py-2 text-sm font-medium text-white hover:bg-emerald-600 disabled:opacity-50"
            :disabled="submitting || (mode === 'public' && !name.trim()) || (mode === 'dm' && !dmPeer)"
          >
            {{ submitting ? "提交中…" : "创建" }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from "vue";
import { createChannel, createDm, searchUsers, type UserSearchItem } from "../api";
import { useToast } from "../composables/useToast";

interface Props {
  visible: boolean;
  mode: "public" | "private" | "dm" | null;
  isAdmin: boolean;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  close: [];
  created: [channelId: string];
}>();

const toast = useToast();

const name = ref("");
const topic = ref("");
const query = ref("");
const results = ref<UserSearchItem[]>([]);
const isSearching = ref(false);
const submitting = ref(false);

const selected = ref<Map<number, UserSearchItem>>(new Map());
const dmPeerId = ref<number | null>(null);
let searchTimer: ReturnType<typeof setTimeout> | null = null;

const mode = computed(() => props.mode);

const title = computed(() => {
  if (mode.value === "public") return "创建公共频道";
  if (mode.value === "private") return "创建私密房间";
  if (mode.value === "dm") return "新建私信（DM）";
  return "创建";
});

const selectedUsers = computed(() => Array.from(selected.value.values()));
const dmPeer = computed(() => {
  if (dmPeerId.value == null) return null;
  return selected.value.get(dmPeerId.value) || results.value.find((u) => u.id === dmPeerId.value) || null;
});

function resetForm() {
  name.value = "";
  topic.value = "";
  query.value = "";
  results.value = [];
  selected.value = new Map();
  dmPeerId.value = null;
  isSearching.value = false;
  submitting.value = false;
}

function isSelected(userId: number) {
  if (mode.value === "dm") return dmPeerId.value === userId;
  return selected.value.has(userId);
}

function toggleSelect(user: UserSearchItem) {
  if (mode.value === "dm") {
    dmPeerId.value = user.id;
    selected.value.set(user.id, user);
    return;
  }

  if (selected.value.has(user.id)) {
    selected.value.delete(user.id);
  } else {
    selected.value.set(user.id, user);
  }
}

function removeSelected(userId: number) {
  selected.value.delete(userId);
  if (dmPeerId.value === userId) dmPeerId.value = null;
}

async function doSearch() {
  const q = query.value.trim();
  if (!q) {
    results.value = [];
    return;
  }
  isSearching.value = true;
  try {
    const res = await searchUsers(q);
    results.value = res.items || [];
  } catch (e) {
    toast.error("搜索用户失败", e instanceof Error ? e.message : String(e));
  } finally {
    isSearching.value = false;
  }
}

function onQueryChange() {
  if (searchTimer) clearTimeout(searchTimer);
  searchTimer = setTimeout(doSearch, 250);
}

async function submit() {
  if (!mode.value) return;
  if (mode.value === "public" && !props.isAdmin) return;

  submitting.value = true;
  try {
    if (mode.value === "dm") {
      if (!dmPeer.value) return;
      const channel = await createDm(dmPeer.value.id);
      emit("created", String(channel.id));
      resetForm();
      return;
    }

    const channel = await createChannel({
      visibility: mode.value === "public" ? "PUBLIC" : "PRIVATE",
      name: name.value.trim() || undefined,
      topic: topic.value.trim() || undefined,
      memberIds: mode.value === "private" ? selectedUsers.value.map((u) => u.id) : undefined,
    });
    emit("created", String(channel.id));
    resetForm();
  } catch (e) {
    toast.error("创建失败", e instanceof Error ? e.message : String(e));
  } finally {
    submitting.value = false;
  }
}

watch(
  () => [props.visible, props.mode] as const,
  ([visible]) => {
    if (visible) resetForm();
  }
);

onBeforeUnmount(() => {
  if (searchTimer) clearTimeout(searchTimer);
});
</script>
