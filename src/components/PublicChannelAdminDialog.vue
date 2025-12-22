<template>
  <Teleport to="body">
    <Transition name="fade">
      <div
        v-if="visible"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        @click.self="close"
      >
        <Transition name="scale">
          <div
            v-if="visible"
            class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-5 shadow-xl dark:border-[#232832] dark:bg-[#12151c]"
            @click.stop
          >
            <div class="mb-4 flex items-center justify-between">
              <div class="min-w-0">
                <div class="text-sm font-semibold text-slate-900 dark:text-slate-100">公共频道管理</div>
                <div class="mt-1 text-xs text-slate-500 dark:text-slate-400">慢速模式、禁言、举报等治理能力</div>
              </div>
              <button
                type="button"
                class="flex h-9 w-9 items-center justify-center rounded-full text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:text-slate-500 dark:hover:bg-[#1a1f29] dark:hover:text-slate-200"
                aria-label="关闭"
                @click="close"
              >
                <PhX class="h-4 w-4" />
              </button>
            </div>

            <div class="rounded-2xl border border-slate-200 bg-slate-50 p-4 dark:border-[#232832] dark:bg-[#0f1115]">
              <div class="mb-2 text-xs font-semibold text-slate-900 dark:text-slate-100">慢速模式</div>
              <div class="flex items-center gap-3">
                <div class="relative w-full">
                  <select
                    v-model.number="draftSlowMode"
                    class="h-9 w-full appearance-none rounded-xl border border-slate-200 bg-white pl-4 pr-12 text-sm text-slate-900 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-100"
                  >
                    <option :value="0">关闭</option>
                    <option :value="3">3 秒 / 条</option>
                    <option :value="10">10 秒 / 条</option>
                    <option :value="30">30 秒 / 条</option>
                  </select>
                  <div class="pointer-events-none absolute inset-y-0 right-0 flex items-center pr-4 text-slate-500 dark:text-slate-300">
                    <PhCaretDown class="h-4 w-4" />
                  </div>
                </div>
                <button
                  type="button"
                  class="h-9 shrink-0 whitespace-nowrap rounded-xl bg-slate-900 px-5 text-xs font-semibold text-white hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50 dark:bg-slate-200 dark:text-slate-900 dark:hover:bg-white"
                  :disabled="saving"
                  @click="save"
                >
                  {{ saving ? "保存中…" : "保存" }}
                </button>
              </div>
              <div v-if="error" class="mt-2 text-xs text-rose-600">{{ error }}</div>
              <div v-else-if="savedHint" class="mt-2 text-xs text-slate-500 dark:text-slate-400">
                已保存
              </div>
            </div>

            <div class="mt-3 rounded-2xl border border-slate-200 bg-white p-4 dark:border-[#232832] dark:bg-[#12151c]">
              <div class="mb-2 flex items-center justify-between gap-2">
                <div class="text-xs font-semibold text-slate-900 dark:text-slate-100">发布公告</div>
                <div class="text-[11px] text-slate-500 dark:text-slate-400">自动置顶并展示在侧边栏</div>
              </div>
              <textarea
                v-model="announceText"
                rows="3"
                placeholder="输入公告/通知内容…"
                class="w-full resize-none rounded-2xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-300/70 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-100 dark:placeholder:text-slate-500 dark:focus:ring-[#2a303c]"
              />
              <div class="mt-2 flex items-center justify-end">
                <button
                  type="button"
                  class="h-9 shrink-0 whitespace-nowrap rounded-xl bg-slate-900 px-5 text-xs font-semibold text-white hover:bg-slate-800 disabled:cursor-not-allowed disabled:opacity-50 dark:bg-slate-200 dark:text-slate-900 dark:hover:bg-white"
                  :disabled="announceSaving || announceText.trim().length < 1"
                  @click="publish"
                >
                  {{ announceSaving ? "发布中…" : "发布" }}
                </button>
              </div>
              <div v-if="announceError" class="mt-2 text-xs text-rose-600">{{ announceError }}</div>
            </div>

            <div class="mt-3 rounded-2xl border border-slate-200 bg-white p-4 dark:border-[#232832] dark:bg-[#12151c]">
              <div class="mb-2 flex items-center justify-between">
                <div class="text-xs font-semibold text-slate-900 dark:text-slate-100">
                  未处理举报
                  <span class="ml-1 text-[11px] font-normal text-slate-500 dark:text-slate-400">
                    {{ reports.length }} 条
                  </span>
                </div>
                <button
                  type="button"
                  class="rounded-lg border border-slate-200 bg-white px-2 py-1 text-[11px] text-slate-600 hover:bg-slate-50 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-300 dark:hover:bg-[#1a1f29]"
                  @click="loadReports"
                >
                  刷新
                </button>
              </div>

              <div v-if="reportsLoading" class="text-xs text-slate-500 dark:text-slate-400">加载中…</div>
              <div v-else-if="reports.length === 0" class="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-400">
                暂无举报
              </div>
              <div v-else class="max-h-64 space-y-2 overflow-y-auto pr-1 thin-scrollbar">
                <div
                  v-for="r in reports"
                  :key="`report-${r.id}`"
                  class="rounded-2xl border border-slate-200 bg-white p-3 dark:border-[#232832] dark:bg-[#0f1115]"
                >
                  <div class="flex items-start justify-between gap-2">
                    <div class="min-w-0">
                      <div class="truncate text-xs font-semibold text-slate-900 dark:text-slate-100">
                        {{ r.authorName || "未知" }}：{{ r.messagePreview || "（无内容）" }}
                      </div>
                      <div class="mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                        举报人：{{ r.reportedByUserName }} · {{ formatDate(r.createdAt) }}
                      </div>
                      <div class="mt-2 rounded-xl border border-slate-200 bg-slate-50 px-2 py-2 text-xs text-slate-700 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-200">
                        {{ r.reason }}
                      </div>
                    </div>
                    <div class="flex flex-none flex-col gap-2">
                      <button
                        type="button"
                        class="rounded-xl bg-slate-900 px-3 py-2 text-[11px] font-semibold text-white hover:bg-slate-800 dark:bg-slate-200 dark:text-slate-900 dark:hover:bg-white"
                        @click="handleRevokeFromReport(r)"
                      >
                        撤回
                      </button>
                      <button
                        type="button"
                        class="rounded-xl border border-slate-200 bg-white px-3 py-2 text-[11px] font-semibold text-slate-700 hover:bg-slate-50 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-200 dark:hover:bg-[#1a1f29]"
                        @click="handleResolve(r)"
                      >
                        已处理
                      </button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="reportsError" class="mt-2 text-xs text-rose-600">{{ reportsError }}</div>
            </div>

            <div class="mt-4 text-[11px] leading-relaxed text-slate-500 dark:text-slate-400">
              提示：慢速模式仅对公共频道生效；发送过快会给出错误提示。
            </div>

            <div class="mt-4 flex items-center justify-between rounded-2xl border border-rose-200/60 bg-rose-50/40 p-4 dark:border-rose-500/20 dark:bg-rose-500/5">
              <div class="min-w-0">
                <div class="text-xs font-semibold text-slate-900 dark:text-slate-100">解散频道</div>
                <div class="mt-1 text-[11px] text-slate-500 dark:text-slate-400">
                  删除公共频道及其历史消息（不可恢复）。
                </div>
              </div>
              <button
                type="button"
                class="shrink-0 rounded-xl border border-rose-200 bg-white px-3 py-2 text-[11px] font-semibold text-rose-600 hover:bg-rose-50 dark:border-rose-500/30 dark:bg-[#12151c] dark:text-rose-300 dark:hover:bg-rose-500/10"
                @click="showDeleteConfirm = true"
              >
                解散
              </button>
            </div>
          </div>
        </Transition>
      </div>
    </Transition>
  </Teleport>

  <ConfirmDialog
    v-model:visible="showDeleteConfirm"
    title="解散公共频道"
    message="确定要解散该公共频道吗？这会删除频道及其历史消息，且不可恢复。"
    confirm-text="解散"
    cancel-text="取消"
    @confirm="confirmDelete"
  />
</template>

<script setup lang="ts">
import { ref, watch } from "vue";
import { PhCaretDown, PhX } from "@phosphor-icons/vue";
import { deletePublicChannel, getPublicChannelSettings, listAdminMessageReports, publishPublicAnnouncement, resolveAdminMessageReport, revokeMessage, updatePublicChannelSettings, type AdminMessageReportItem } from "../api";
import ConfirmDialog from "./ConfirmDialog.vue";

interface Props {
  visible: boolean;
  channelId: string;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  "update:visible": [value: boolean];
  changed: [slowModeSeconds: number];
  deleted: [channelId: string];
}>();

const draftSlowMode = ref(0);
const saving = ref(false);
const error = ref("");
const savedHint = ref(false);
const announceText = ref("");
const announceSaving = ref(false);
const announceError = ref("");
const reports = ref<AdminMessageReportItem[]>([]);
const reportsLoading = ref(false);
const reportsError = ref("");
const showDeleteConfirm = ref(false);

function close() {
  emit("update:visible", false);
}

async function load() {
  error.value = "";
  savedHint.value = false;
  announceText.value = "";
  announceError.value = "";
  const id = Number(props.channelId);
  if (!Number.isFinite(id)) return;
  try {
    const res = await getPublicChannelSettings(id);
    draftSlowMode.value = Number(res.slowModeSeconds || 0);
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e);
  }

  loadReports();
}

async function publish() {
  announceError.value = "";
  const id = Number(props.channelId);
  if (!Number.isFinite(id)) return;
  const content = announceText.value.trim();
  if (!content) return;
  announceSaving.value = true;
  try {
    await publishPublicAnnouncement(id, content, true);
    announceText.value = "";
  } catch (e) {
    announceError.value = e instanceof Error ? e.message : String(e);
  } finally {
    announceSaving.value = false;
  }
}

async function loadReports() {
  reportsError.value = "";
  const id = Number(props.channelId);
  if (!Number.isFinite(id)) return;
  reportsLoading.value = true;
  try {
    const res = await listAdminMessageReports(id);
    reports.value = res.items || [];
  } catch (e) {
    reportsError.value = e instanceof Error ? e.message : String(e);
  } finally {
    reportsLoading.value = false;
  }
}

async function handleResolve(r: AdminMessageReportItem) {
  try {
    await resolveAdminMessageReport(r.id, "");
    reports.value = reports.value.filter((x) => x.id !== r.id);
  } catch (e) {
    reportsError.value = e instanceof Error ? e.message : String(e);
  }
}

async function handleRevokeFromReport(r: AdminMessageReportItem) {
  try {
    await revokeMessage(r.messageId, `举报撤回：${r.reason || ""}`);
    await resolveAdminMessageReport(r.id, "已撤回消息");
    reports.value = reports.value.filter((x) => x.id !== r.id);
  } catch (e) {
    reportsError.value = e instanceof Error ? e.message : String(e);
  }
}

async function confirmDelete() {
  const id = Number(props.channelId);
  if (!Number.isFinite(id)) return;
  try {
    await deletePublicChannel(id);
    emit("deleted", String(id));
    emit("update:visible", false);
  } catch (e) {
    reportsError.value = e instanceof Error ? e.message : String(e);
  } finally {
    showDeleteConfirm.value = false;
  }
}

function formatDate(iso: string): string {
  if (!iso) return "";
  return new Date(iso).toLocaleString("zh-CN", { month: "2-digit", day: "2-digit", hour: "2-digit", minute: "2-digit" });
}

async function save() {
  error.value = "";
  savedHint.value = false;
  const id = Number(props.channelId);
  if (!Number.isFinite(id)) return;
  saving.value = true;
  try {
    const res = await updatePublicChannelSettings(id, draftSlowMode.value);
    draftSlowMode.value = Number(res.slowModeSeconds || 0);
    savedHint.value = true;
    emit("changed", draftSlowMode.value);
    window.setTimeout(() => (savedHint.value = false), 1500);
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e);
  } finally {
    saving.value = false;
  }
}

watch(
  () => [props.visible, props.channelId] as const,
  ([open, id]) => {
    if (!open) return;
    if (!id) return;
    load();
  }
);

watch(
  () => props.visible,
  (open) => {
    document.body.style.overflow = open ? "hidden" : "";
  }
);
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
.scale-enter-active,
.scale-leave-active {
  transition: all 0.2s ease;
}
.scale-enter-from,
.scale-leave-to {
  opacity: 0;
  transform: scale(0.96);
}
</style>
