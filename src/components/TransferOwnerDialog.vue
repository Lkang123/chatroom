<template>
  <Teleport to="body">
    <Transition name="fade">
      <div
        v-if="visible"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
        @click.self="handleCancel"
      >
        <Transition name="scale">
          <div
            v-if="visible"
            class="w-full max-w-sm rounded-2xl bg-white p-6 shadow-xl dark:bg-[#12151c]"
            @click.stop
          >
            <h3 class="mb-2 text-lg font-semibold text-slate-900 dark:text-slate-100">
              转让房主并离开
            </h3>
            <p class="mb-4 text-sm text-slate-600 dark:text-slate-300">
              你是该房间房主，离开前需要把房主转让给一位成员。
            </p>

            <div v-if="sortedEligible.length === 0" class="mb-6 rounded-xl border border-slate-200 bg-slate-50 p-3 text-sm text-slate-600 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-300">
              当前房间没有其他成员可转让。你可以先邀请成员，或改为删除该房间。
            </div>

            <div v-else class="mb-6">
              <label class="mb-2 block text-xs font-medium text-slate-700 dark:text-slate-200">新房主</label>
              <select
                v-model="selectedId"
                class="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-300/70 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-100 dark:focus:ring-[#2a303c]"
              >
                <option v-for="m in sortedEligible" :key="String(m.userId)" :value="String(m.userId)">
                  {{ optionLabel(m) }}
                </option>
              </select>
              <p class="mt-2 text-[11px] text-slate-500 dark:text-slate-400">
                优先建议转让给在线且长期活跃的成员（例如管理员/共同维护者）。
              </p>
            </div>

            <div class="flex gap-3">
              <button
                type="button"
                @click="handleCancel"
                class="flex-1 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-200 dark:hover:bg-[#1a1f29]"
              >
                取消
              </button>
              <button
                type="button"
                :disabled="sortedEligible.length === 0 || !selectedId"
                @click="handleConfirm"
                class="flex-1 rounded-lg bg-emerald-500 px-4 py-2.5 text-sm font-medium text-white hover:bg-emerald-600 disabled:cursor-not-allowed disabled:opacity-50 dark:bg-slate-200 dark:text-slate-900 dark:hover:bg-slate-100"
              >
                转让并离开
              </button>
            </div>
          </div>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch } from "vue";
import type { ChannelMemberItem } from "../api";

interface Props {
  visible: boolean;
  members: ChannelMemberItem[];
  currentUserId: string;
}

const props = defineProps<Props>();
const emit = defineEmits<{
  confirm: [newOwnerUserId: number];
  cancel: [];
  "update:visible": [value: boolean];
}>();

const selectedId = ref<string>("");

const sortedEligible = computed(() => {
  const me = String(props.currentUserId || "");
  const eligible = (props.members || []).filter((m) => String(m.userId) !== me);
  eligible.sort((a, b) => {
    const as = String(a.status || "").toUpperCase();
    const bs = String(b.status || "").toUpperCase();
    const aOnline = as && as !== "OFFLINE";
    const bOnline = bs && bs !== "OFFLINE";
    if (aOnline !== bOnline) return aOnline ? -1 : 1;
    return String(a.userName || "").localeCompare(String(b.userName || ""), "zh");
  });
  return eligible;
});

function optionLabel(m: ChannelMemberItem): string {
  const status = String(m.status || "").toUpperCase();
  const statusText = status && status !== "OFFLINE" ? "在线" : "离线";
  return `${m.userName || "未知"}（${statusText}）`;
}

const handleConfirm = () => {
  const id = Number(selectedId.value);
  if (!Number.isFinite(id)) return;
  emit("confirm", id);
  emit("update:visible", false);
};

const handleCancel = () => {
  emit("cancel");
  emit("update:visible", false);
};

watch(
  () => props.visible,
  (open) => {
    if (open) {
      selectedId.value = sortedEligible.value[0] ? String(sortedEligible.value[0].userId) : "";
      document.body.style.overflow = "hidden";
    } else {
      document.body.style.overflow = "";
    }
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
  transform: scale(0.95);
}
</style>

