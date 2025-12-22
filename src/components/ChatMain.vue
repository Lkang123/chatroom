<template>
  <!--
    中间主聊天区：
    - 顶部：当前频道信息（名称 + 说明 + 搜索框）
    - 中部：消息列表（自己的消息靠右，其他人的消息靠左）
    - 底部：输入框区域（文本输入 + 附件图标 + 表情图标 + 发送按钮）
  -->
  <section class="content-shell flex min-w-0 flex-1 flex-col bg-[#f6fbf2]">
    <!-- 顶部：频道标题栏 -->
    <header
      class="header-shell flex items-center justify-between border-b border-[#e3efd4] bg-white px-4 py-3"
    >
      <div class="flex items-center gap-3">
        <!-- 移动端的“频道”按钮：点击后唤起侧边栏抽屉 -->
        <button
          @click="emit('openMobileSidebar')"
          class="mr-1 flex h-8 w-8 items-center justify-center rounded-md text-emerald-600 hover:bg-emerald-50 lg:hidden"
        >
          <PhList class="h-4 w-4" />
        </button>

        <!-- 标题 + 标签区 -->
        <div class="flex items-start gap-3">
          <div class="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-100 text-emerald-700">
            <PhLeaf class="h-5 w-5" />
          </div>
          <div class="flex flex-col">
          <span class="header-title text-lg font-semibold text-slate-900">
            {{ currentChannel?.name || "聊天" }}
          </span>
          <div class="mt-1 flex flex-wrap items-center gap-2 text-[11px] text-emerald-700">
            <span class="chip-shell inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-emerald-50 px-2 py-0.5">
              <span class="text-emerald-600">#</span>
              {{ currentChannel?.name || "频道" }}
            </span>
            <span class="chip-shell inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-white px-2 py-0.5 text-emerald-700">
              <span class="h-1.5 w-1.5 rounded-full bg-emerald-500"></span>
              {{ onlineCount }} 人在线
            </span>
            <span
              v-if="isPublicTextChannel && effectiveSlowModeSeconds > 0"
              class="chip-shell inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-white px-2 py-0.5 text-emerald-700"
            >
              <span class="h-1.5 w-1.5 rounded-full bg-slate-400"></span>
              慢速 {{ effectiveSlowModeSeconds }}s
            </span>
          </div>
          </div>
        </div>
      </div>

      <!-- 右侧：搜索 + 退出按钮 -->
      <div class="flex items-center gap-2">
        <button
          type="button"
          class="icon-button hidden h-9 w-9 items-center justify-center rounded-full border border-emerald-200 text-emerald-700 hover:bg-emerald-50 md:flex"
          aria-label="搜索"
          title="搜索"
        >
          <PhMagnifyingGlass class="h-4 w-4" />
        </button>
        <button
          v-if="isPublicTextChannel && props.isAdmin"
          type="button"
          class="icon-button flex h-9 w-9 items-center justify-center rounded-full border border-emerald-200 text-emerald-700 hover:bg-emerald-50 md:hidden"
          aria-label="管理"
          title="管理"
          @click="showPublicAdminDialog = true"
        >
          <PhShield class="h-4 w-4" />
        </button>
        <button
          v-if="isPublicTextChannel && props.isAdmin"
          type="button"
          class="pill-button hidden items-center gap-1.5 rounded-full border border-emerald-200 px-3 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-50 md:flex"
          @click="showPublicAdminDialog = true"
        >
          <PhShield class="h-3.5 w-3.5" />
          管理
        </button>
        <button
          v-if="canLeaveActiveChannel"
          type="button"
          class="pill-button flex items-center gap-1.5 rounded-full border border-emerald-200 px-3 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-50"
          @click="handleLeaveClick"
        >
          <PhSignOut class="h-3.5 w-3.5" />
          离开房间
        </button>
      </div>
    </header>

    <!-- 中间：消息列表区域 -->
    <div
      class="flex min-h-0 flex-1 flex-col px-4 py-3 bg-[#f6fbf2] dark:bg-[#0f1115]"
    >
      <div
        class="content-card relative flex min-h-0 flex-1 flex-col overflow-hidden rounded-2xl border border-[#e3efd4] bg-white dark:border-[#232832] dark:bg-[#12151c]"
      >
        <!-- 置顶消息：固定在列表顶部（不随消息滚动），避免“半悬浮”观感 -->
        <div
          v-if="isPublicTextChannel && pinnedDisplayMessages.length > 0"
          class="border-b border-emerald-100 bg-white/95 px-4 py-3 backdrop-blur dark:border-[#232832] dark:bg-[#12151c]/95"
        >
          <div class="rounded-2xl border border-emerald-100 bg-emerald-50/40 p-3 dark:border-[#232832] dark:bg-[#0f1115]">
            <div class="flex items-center justify-between">
              <div class="flex items-center gap-1.5 text-xs font-semibold text-slate-900 dark:text-slate-100">
                <PhPushPin class="h-4 w-4 text-slate-500 dark:text-slate-300" />
                置顶消息
              </div>
              <div class="text-[11px] text-slate-500 dark:text-slate-400">
                {{ pinnedDisplayMessages.length }} 条
              </div>
            </div>
            <div class="mt-2 space-y-1">
              <div
                v-for="pm in pinnedDisplayMessages.slice(0, 3)"
                :key="`pin-${pm.id}`"
                class="flex w-full items-center gap-2 rounded-xl border border-emerald-100 bg-white px-2 py-2 text-[12px] text-slate-700 hover:bg-emerald-50 dark:border-[#232832] dark:bg-[#12151c] dark:text-slate-200 dark:hover:bg-[#1a1f29]"
                :class="highlightedPinnedMessageId === pm.id ? 'ring-2 ring-emerald-400/70' : ''"
              >
                <button
                  type="button"
                  class="flex min-w-0 flex-1 items-center gap-2 text-left"
                  @click="jumpToMessage(pm.id)"
                >
                  <span class="inline-flex h-5 w-5 items-center justify-center rounded-lg bg-slate-100 text-slate-500 dark:bg-[#0f1115] dark:text-slate-300">
                    <PhPushPin class="h-3.5 w-3.5" />
                  </span>
                  <span class="min-w-0 flex-1 truncate">
                    {{ firstLinePreview(pm.content) || "（已撤回或空内容）" }}
                  </span>
                </button>
                <button
                  v-if="canModeratePublicChannel"
                  type="button"
                  class="flex h-8 w-8 flex-none items-center justify-center rounded-lg border border-emerald-100 bg-white text-slate-500 hover:bg-emerald-50 hover:text-slate-700 dark:border-[#232832] dark:bg-[#0f1115] dark:text-slate-300 dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                  aria-label="取消置顶"
                  title="取消置顶"
                  @click.stop="handlePinToggle(pm)"
                >
                  <PhX class="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 可滚动消息列表 -->
        <div
          ref="listRef"
          @scroll.passive="onListScroll"
          class="thin-scrollbar relative min-h-0 flex-1 overflow-y-auto p-4 pb-6"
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
          v-if="props.isLoadingInitial && !isHydrating && channelMessages.length === 0"
          class="flex h-full min-h-[320px] flex-col items-center justify-center gap-3 text-center"
        >
          <div class="h-8 w-8 animate-spin rounded-full border-2 border-emerald-200 border-t-emerald-600 dark:border-[#232832] dark:border-t-slate-200" />
          <div class="text-sm font-semibold text-slate-900 dark:text-slate-100">加载消息中…</div>
          <div class="max-w-[18rem] text-xs leading-relaxed text-slate-500 dark:text-slate-400">
            首次进入会稍慢一点。
          </div>
        </div>

        <div
          v-else-if="!isHydrating && channelMessages.length === 0 && !props.hasMore && !props.isLoadingMore"
          class="flex h-full min-h-[320px] flex-col items-center justify-center gap-3 text-center"
        >
          <div
            class="flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-50 text-emerald-600 dark:bg-[#1a1f29] dark:text-slate-200"
          >
            <PhChatCircleText class="h-6 w-6" />
          </div>
          <div class="text-sm font-semibold text-slate-900 dark:text-slate-100">暂无消息</div>
          <div class="max-w-[18rem] text-xs leading-relaxed text-slate-500 dark:text-slate-400">
            发送第一条消息，开始聊天吧。
          </div>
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
              class="my-4 flex items-center justify-center text-[11px] text-slate-500"
            >
              <div class="h-px flex-1 bg-emerald-100" />
              <span
                class="mx-3 rounded-full border border-emerald-200 bg-white px-3 py-0.5 text-emerald-700"
              >
                今天
              </span>
              <div class="h-px flex-1 bg-emerald-100" />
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
                :src="getUserAvatarSrc(authorOf(msg), 80)"
                :alt="authorOf(msg)?.name"
                class="h-10 w-10 rounded-full object-cover"
              />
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
                <span class="text-sm font-semibold text-slate-900">
                  {{ authorOf(msg)?.name }}
                </span>
                <div class="flex items-baseline gap-1" :class="isMine(msg) ? 'flex-row-reverse' : ''">
                  <span class="text-xs text-slate-500">
                    {{ formatTime(msg.createdAt) }}
                  </span>
                  <span v-if="isMine(msg)" class="relative select-none">
                    <button
                      v-if="currentChannel?.type !== 'dm'"
                      type="button"
                      class="text-xs text-slate-400 hover:text-slate-600"
                      @click="openReadPanel(msg)"
                    >
                      {{ readIndicatorText(msg) }}
                    </button>
                    <span
                      v-else
                      class="text-xs text-slate-400"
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
                <div
                  v-if="isPublicTextChannel"
                  class="pointer-events-none absolute top-1/2 -translate-y-1/2 flex items-center gap-1 opacity-0 transition group-hover:opacity-100"
                  :class="isMine(msg) ? 'right-full mr-12' : 'left-full ml-12'"
                >
                  <button
                    v-if="!isMine(msg)"
                    type="button"
                    class="pointer-events-auto flex h-8 w-8 items-center justify-center rounded-full bg-white text-slate-500 shadow-sm ring-1 ring-emerald-100 hover:bg-emerald-50 hover:text-slate-700 dark:bg-[#12151c] dark:text-slate-300 dark:ring-[#232832] dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                    title="举报"
                    aria-label="举报"
                    @click="openReport(msg)"
                  >
                    <PhWarningCircle class="h-4 w-4" />
                  </button>

                  <button
                    v-if="canModeratePublicChannel"
                    type="button"
                    class="pointer-events-auto flex h-8 w-8 items-center justify-center rounded-full bg-white text-slate-500 shadow-sm ring-1 ring-emerald-100 hover:bg-emerald-50 hover:text-slate-700 dark:bg-[#12151c] dark:text-slate-300 dark:ring-[#232832] dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                    :title="msg.pinned ? '取消置顶' : '置顶'"
                    :aria-label="msg.pinned ? '取消置顶' : '置顶'"
                    @click="handlePinToggle(msg)"
                  >
                    <PhPushPin class="h-4 w-4" />
                  </button>

                  <button
                    v-if="canModeratePublicChannel && !msg.revoked"
                    type="button"
                    class="pointer-events-auto flex h-8 w-8 items-center justify-center rounded-full bg-white text-slate-500 shadow-sm ring-1 ring-emerald-100 hover:bg-emerald-50 hover:text-slate-700 dark:bg-[#12151c] dark:text-slate-300 dark:ring-[#232832] dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                    title="撤回"
                    aria-label="撤回"
                    @click="openRevoke(msg)"
                  >
                    <PhX class="h-4 w-4" />
                  </button>

                  <button
                    v-if="canModeratePublicChannel && !isMine(msg)"
                    type="button"
                    class="pointer-events-auto flex h-8 w-8 items-center justify-center rounded-full bg-white text-slate-500 shadow-sm ring-1 ring-emerald-100 hover:bg-emerald-50 hover:text-slate-700 dark:bg-[#12151c] dark:text-slate-300 dark:ring-[#232832] dark:hover:bg-[#1a1f29] dark:hover:text-slate-100"
                    title="禁言 10 分钟"
                    aria-label="禁言 10 分钟"
                    @click="handleMuteAuthor(msg)"
                  >
                    <PhShield class="h-4 w-4" />
                  </button>
                </div>
                <button
                  type="button"
                  class="pointer-events-auto absolute top-1/2 -translate-y-1/2 rounded-full bg-white p-1 text-emerald-600 opacity-0 shadow-sm ring-1 ring-emerald-100 transition hover:text-emerald-700 group-hover:opacity-100"
                  :class="isMine(msg) ? '-left-8' : '-right-8'"
                  @click="startReply(msg)"
                  aria-label="回复"
                >
                  <PhArrowBendUpLeft class="h-4 w-4" />
                </button>

                <div
                  class="message-bubble rounded-2xl px-4 py-2.5 text-sm break-words overflow-wrap-anywhere ring-2 ring-transparent"
                  :class="[
                    isMine(msg)
                      ? 'message-bubble-mine bg-[#e6f5d8] text-emerald-900 rounded-br-sm'
                      : 'message-bubble-other bg-white text-slate-900 rounded-bl-sm border border-[#e3efd4]',
                    highlightedMessageId === msg.id ? 'ring-emerald-400/70' : '',
                  ]"
                  style="word-break: break-word; overflow-wrap: anywhere;"
                >
                  <button
                    v-if="msg.replyTo"
                    type="button"
                    class="reply-chip mb-2 block w-full rounded-lg border-l-2 border-emerald-200 bg-emerald-50 px-2 py-1 text-left text-xs text-emerald-800 hover:bg-emerald-100"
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
                :src="getUserAvatarSrc(authorOf(msg), 80)"
                :alt="authorOf(msg)?.name"
                class="h-10 w-10 rounded-full object-cover"
              />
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
            class="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white shadow-lg shadow-emerald-600/20 hover:bg-emerald-700"
            @click="jumpToLatest"
          >
            <PhArrowDown class="h-3.5 w-3.5" />
            有 {{ newMessageCount }} 条新消息
          </button>
        </div>

        <div
          v-if="isHydrating"
          class="pointer-events-none absolute inset-0 flex items-center justify-center rounded-xl bg-white/70 text-xs text-slate-600 backdrop-blur-sm dark:bg-black/40 dark:text-slate-200"
        >
          正在定位到最新消息…
        </div>
        </div>
      </div>

      <!-- 底部：输入区域 -->
      <div
        class="input-shell mt-3 border-t border-emerald-100 py-3 px-3 bg-white/90 flex flex-col dark:border-[#232832] dark:bg-[#12151c]"
      >
        <div v-if="typingUsers?.length" class="mb-2 w-full px-2 text-xs text-emerald-700">
          {{ typingUsers.join("、") }} 正在输入...
        </div>
        <div
          v-if="replyToTarget"
          class="mb-2 flex items-center justify-between gap-2 rounded-xl border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800 shadow-sm"
        >
          <button
            type="button"
            class="min-w-0 flex-1 truncate text-left"
            @click="jumpToMessage(replyToTarget.id)"
          >
            <span class="inline-flex items-center gap-1.5">
              <PhArrowBendUpLeft class="h-3.5 w-3.5 text-emerald-600" />
              <span class="truncate">
                回复 {{ authorOf(replyToTarget)?.name || "未知" }}：{{ firstLinePreview(replyToTarget.content) }}
              </span>
            </span>
          </button>
          <button
            type="button"
            class="rounded-md p-1 text-emerald-600 hover:bg-emerald-100 hover:text-emerald-700"
            @click="cancelReply"
            aria-label="取消回复"
          >
            <PhX class="h-4 w-4" />
          </button>
        </div>
        <form class="flex w-full items-center gap-2" @submit.prevent="submit">
          <div class="relative flex-1">
            <!-- 附件图标（只是视觉上的占位） -->
            <div
              class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2"
            >
              <PhPaperclip class="h-4 w-4 text-emerald-600" />
            </div>

            <!-- 文本输入框，使用 v-model:draft 父组件传入的值 -->
            <textarea
              :value="draft"
              @input="onInput"
              @keydown="onKeyDown"
              :placeholder="placeholderText"
              rows="1"
              ref="textareaRef"
              class="chat-input min-h-[2.75rem] max-h-32 w-full resize-none rounded-2xl border border-emerald-200 bg-white px-9 py-2.5 text-sm leading-relaxed text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-300/70 overflow-y-auto"
              style="word-break: break-word; overflow-wrap: anywhere;"
            ></textarea>

            <!-- 表情图标（只是视觉上的占位） -->
            <div
              class="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2"
            >
              <PhSmiley class="h-4 w-4 text-emerald-600" />
            </div>
          </div>

          <!-- 发送按钮 -->
          <button
            type="submit"
            class="flex h-[2.75rem] w-[2.75rem] items-center justify-center rounded-full bg-emerald-500 text-white hover:bg-emerald-600"
          >
            <PhPaperPlaneRight class="h-4 w-4" />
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
    <div class="w-[560px] max-w-[92vw] overflow-hidden rounded-2xl bg-white shadow-xl">
      <div class="flex items-center justify-between border-b border-emerald-100 px-4 py-3">
        <span class="text-sm font-semibold text-slate-900">消息接收人列表</span>
        <button
          type="button"
          class="rounded-md p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
          @click="closeReadPanel"
          aria-label="关闭"
        >
          <PhX class="h-4 w-4" />
        </button>
      </div>
      <div class="px-4 py-3 text-xs text-slate-500" v-if="isReadPanelLoading">
        正在加载已读信息...
      </div>
      <div class="grid grid-cols-2 gap-4 px-4 pb-4" v-else>
        <div class="min-w-0 rounded-xl border border-emerald-100 bg-emerald-50/40 p-3">
          <div class="mb-2 text-xs font-semibold text-slate-700">
            {{ readPanelReadItems.length }} 人已读
          </div>
          <div class="max-h-[360px] space-y-2 overflow-y-auto pr-1 thin-scrollbar">
            <div v-if="readPanelReadItems.length === 0" class="text-xs text-slate-400">
              暂无已读
            </div>
            <div v-for="item in readPanelReadItems" :key="`read-${item.userId}`" class="flex items-center gap-2">
              <img
                :src="getUserAvatarSrc({ id: item.userId, name: item.userName, avatarSeed: item.avatarSeed }, 56)"
                :alt="item.userName"
                class="h-7 w-7 rounded-full object-cover"
              />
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
                :src="getUserAvatarSrc({ id: item.userId, name: item.userName, avatarSeed: item.avatarSeed }, 56)"
                :alt="item.userName"
                class="h-7 w-7 rounded-full object-cover"
              />
              <span class="text-xs text-slate-700 dark:text-slate-200">{{ item.userName }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>

  <ConfirmDialog
    v-model:visible="showLeaveDialog"
    title="离开房间"
    message="确定要离开该房间吗？离开后不会退出登录。"
    confirm-text="离开"
    cancel-text="取消"
    @confirm="handleLeaveConfirm"
  />

  <TransferOwnerDialog
    v-model:visible="showTransferDialog"
    :members="activeMembers"
    :current-user-id="props.currentUserId"
    @confirm="handleTransferConfirm"
  />

  <PublicChannelAdminDialog
    v-model:visible="showPublicAdminDialog"
    :channel-id="props.activeChannelId"
    @changed="handlePublicSettingsChanged"
    @deleted="handlePublicChannelDeleted"
  />

  <TextAreaPromptDialog
    v-model:visible="showReportDialog"
    title="举报消息"
    description="请简要说明举报原因（仅管理员可见）。"
    placeholder="例如：辱骂、人身攻击、广告引流、涉黄涉政等…"
    confirm-text="提交举报"
    :min-length="3"
    @confirm="handleReportConfirm"
    @cancel="clearReportTarget"
  />

  <TextAreaPromptDialog
    v-model:visible="showRevokeDialog"
    title="撤回消息"
    description="可选：填写撤回原因（会记录在后台，前台不会显示）。"
    placeholder="（可不填）"
    confirm-text="撤回"
    :min-length="0"
    @confirm="handleRevokeConfirm"
    @cancel="clearRevokeTarget"
  />
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from "vue";
import {
  PhArrowBendUpLeft,
  PhArrowDown,
  PhChatCircleText,
  PhLeaf,
  PhList,
  PhMagnifyingGlass,
  PhPushPin,
  PhPaperclip,
  PhPaperPlaneRight,
  PhShield,
  PhSignOut,
  PhSmiley,
  PhWarningCircle,
  PhX,
} from "@phosphor-icons/vue";
import type { Message, Channel, User } from "../types";
import {
  getChannelMembers,
  getPinnedMessages,
  mutePublicChannelUser,
  pinMessage,
  reportMessage,
  revokeMessage,
  unpinMessage,
  getMessageReadBy,
  markMessagesAsRead,
  type ChannelMemberItem,
  type MessageReadByItem,
} from "../api";
import { useToast } from "../composables/useToast";
import { useWebSocket } from "../composables/useWebSocket";
import ConfirmDialog from "./ConfirmDialog.vue";
import TransferOwnerDialog from "./TransferOwnerDialog.vue";
import PublicChannelAdminDialog from "./PublicChannelAdminDialog.vue";
import TextAreaPromptDialog from "./TextAreaPromptDialog.vue";
import { getUserAvatarSrc } from "../utils/avatar";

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
  isAdmin?: boolean;
  typingUsers?: string[];
  hasMore?: boolean;
  isLoadingMore?: boolean;
  isLoadingInitial?: boolean;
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
  // 离开当前私密房间（不退出账号）
  "leave-channel": [channelId: string];
  // 房主：转让房主并离开
  "transfer-owner-and-leave": [payload: { channelId: string; newOwnerUserId: number }];
  // 公共频道：解散
  "public-channel-deleted": [channelId: string];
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

watch(
  () => props.activeChannelId,
  (channelId) => {
    loadMembersForChannel(channelId);
  },
  { immediate: true }
);

const onlineCount = computed(() => {
  const members = membersCache.value.get(props.activeChannelId);
  if (members && members.length > 0) {
    const hasStatus = members.some((m) => m.status != null);
    if (!hasStatus) return members.length;
    return members.filter((m) => (m.status || "").toUpperCase() !== "OFFLINE").length;
  }
  return currentChannel.value?.memberCount ?? 0;
});

// 只取出当前频道对应的消息，并按时间排序
const channelMessages = computed(() =>
  props.messages
    // 公告统一展示在右侧信息栏，不混入聊天消息流。
    .filter((m) => m.channelId === props.activeChannelId && !m.announcement)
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
let resizeObserver: ResizeObserver | null = null;
const shouldKeepAtBottom = ref(true);
let pendingInitialPosition = false;
let hydrationTimer: ReturnType<typeof setTimeout> | null = null;
let loadMoreCooldownTimer: ReturnType<typeof setTimeout> | null = null;
const pendingPrepend = ref<{ prevScrollHeight: number; prevScrollTop: number } | null>(null);
const newMessageCount = ref(0);
const replyToTarget = ref<Message | null>(null);
const highlightedMessageId = ref<string | null>(null);
const toast = useToast();
const ws = useWebSocket();
const showLeaveDialog = ref(false);
const showTransferDialog = ref(false);
const showPublicAdminDialog = ref(false);
const slowModeSeconds = ref(0);
const pinnedMessages = ref<Message[]>([]);
const isPinnedLoading = ref(false);
const highlightedPinnedMessageId = ref<string | null>(null);
const showReportDialog = ref(false);
const reportTarget = ref<Message | null>(null);
const showRevokeDialog = ref(false);
const revokeTarget = ref<Message | null>(null);
let presenceSubscribed = false;
let stickToBottomTimer: ReturnType<typeof setTimeout> | null = null;
let stickToBottomEndAt = 0;

function stopStickToBottom() {
  if (stickToBottomTimer) {
    clearTimeout(stickToBottomTimer);
    stickToBottomTimer = null;
  }
  stickToBottomEndAt = 0;
}

function startStickToBottom(durationMs = 1200) {
  stopStickToBottom();
  stickToBottomEndAt = Date.now() + durationMs;
  let lastHeight = -1;
  let stableCount = 0;

  const tick = () => {
    if (!pendingInitialPosition) {
      stopStickToBottom();
      return;
    }
    const el = listRef.value;
    if (el) {
      const h = el.scrollHeight;
      if (h === lastHeight) stableCount += 1;
      else {
        stableCount = 0;
        lastHeight = h;
      }
    }

    scrollToBottomNow();
    if (stableCount >= 6 && isListNearBottom(2)) {
      pendingInitialPosition = false;
      stopStickToBottom();
      return;
    }
    if (Date.now() >= stickToBottomEndAt) {
      pendingInitialPosition = false;
      stopStickToBottom();
      return;
    }
    stickToBottomTimer = setTimeout(tick, 50);
  };

  // 立即执行一轮，避免首屏停在中间。
  tick();
}

function handlePublicSettingsChanged(nextSlowModeSeconds: number) {
  slowModeSeconds.value = nextSlowModeSeconds;
}

function handlePublicChannelDeleted(channelId: string) {
  emit("public-channel-deleted", channelId);
}

const canLeaveActiveChannel = computed(() => {
  const channel = currentChannel.value;
  if (!channel) return false;
  const visibility = (channel.visibility || "").toUpperCase();
  return visibility === "PRIVATE" && (channel.type || "").toLowerCase() !== "dm";
});

const isPublicTextChannel = computed(() => {
  const channel = currentChannel.value;
  if (!channel) return false;
  const visibility = (channel.visibility || "").toUpperCase();
  return visibility === "PUBLIC" && (channel.type || "").toLowerCase() === "text";
});

const lastPinnedTriggerId = ref<string>("");

watch(
  () => props.activeChannelId,
  () => {
    slowModeSeconds.value = 0;
    refreshPinned();
  }
);

watch(
  () => channelMessages.value.at(-1)?.id,
  (lastId) => {
    if (!isPublicTextChannel.value) return;
    if (!lastId || lastPinnedTriggerId.value === lastId) return;
    const last = channelMessages.value.at(-1);
    if (!last) return;
    if (last.pinned) {
      lastPinnedTriggerId.value = lastId;
      refreshPinned();
    }
  }
);

const effectiveSlowModeSeconds = computed(() => {
  const fromDialog = slowModeSeconds.value || 0;
  const fromChannel = currentChannel.value?.slowModeSeconds ?? 0;
  return fromDialog || fromChannel || 0;
});

async function refreshPinned() {
  pinnedMessages.value = [];
  if (!isPublicTextChannel.value) return;
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) return;
  isPinnedLoading.value = true;
  try {
    const res = await getPinnedMessages(channelId);
    pinnedMessages.value = (res.items || []).map(apiMessageToLocalMessage);
  } catch {
    pinnedMessages.value = [];
  } finally {
    isPinnedLoading.value = false;
  }
}

function apiMessageToLocalMessage(api: any): Message {
  const rawAuthor = api?.author;
  const authorId = String(rawAuthor?.id ?? api?.authorId ?? "");
  const author = rawAuthor
    ? {
        id: String(rawAuthor.id),
        name: String(rawAuthor.name || ""),
        avatarUrl: rawAuthor.avatarUrl,
        avatarSeed: rawAuthor.avatarSeed,
        title: rawAuthor.title,
        status: String(rawAuthor.status || "ONLINE").toLowerCase(),
      }
    : null;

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
    replyTo: api?.replyTo
      ? {
          id: String(api.replyTo.id),
          authorName: api.replyTo.authorName,
          contentPreview: api.replyTo.contentPreview,
          deleted: api.replyTo.deleted,
        }
      : null,
    createdAt: String(api?.createdAt ?? new Date().toISOString()),
    isMine: authorId === props.currentUserId,
    readCount: Number.isFinite(api?.readCount) ? api.readCount : 0,
    isReadByMe: Boolean(api?.isReadByMe),
    ...(author ? { author } : {}),
  } as any;
}

const canModeratePublicChannel = computed(() => Boolean(isPublicTextChannel.value && props.isAdmin));
const pinnedDisplayMessages = computed(() => pinnedMessages.value.filter((m) => !m.announcement));

async function handlePinToggle(msg: Message) {
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  const messageId = Number(msg.id);
  if (!Number.isFinite(channelId) || channelId <= 0 || !Number.isFinite(messageId)) return;
  try {
    if (msg.pinned) {
      await unpinMessage(channelId, messageId);
    } else {
      await pinMessage(channelId, messageId);
    }
    refreshPinned();
  } catch (e) {
    toast.error(e instanceof Error ? e.message : String(e));
  }
}

function openReport(msg: Message) {
  reportTarget.value = msg;
  showReportDialog.value = true;
}

function clearReportTarget() {
  reportTarget.value = null;
}

async function handleReportConfirm(text: string) {
  const messageId = Number(reportTarget.value?.id);
  if (!Number.isFinite(messageId)) return;
  try {
    await reportMessage(messageId, text);
  } catch (e) {
    toast.error(e instanceof Error ? e.message : String(e));
  }
}

function openRevoke(msg: Message) {
  revokeTarget.value = msg;
  showRevokeDialog.value = true;
}

function clearRevokeTarget() {
  revokeTarget.value = null;
}

async function handleRevokeConfirm(text: string) {
  const messageId = Number(revokeTarget.value?.id);
  if (!Number.isFinite(messageId)) return;
  try {
    await revokeMessage(messageId, text);
    refreshPinned();
  } catch (e) {
    toast.error(e instanceof Error ? e.message : String(e));
  }
}

async function handleMuteAuthor(msg: Message) {
  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  const userId = Number(getAuthorId(msg));
  if (!Number.isFinite(channelId) || channelId <= 0 || !Number.isFinite(userId)) return;
  try {
    await mutePublicChannelUser(channelId, userId, 10, "管理员禁言");
  } catch (e) {
    toast.error(e instanceof Error ? e.message : String(e));
  }
}

const isOwnerOfActiveChannel = computed(() => {
  const role = (currentChannel.value?.myRole || "").toUpperCase();
  return role === "OWNER";
});

const activeMembers = computed(() => membersCache.value.get(props.activeChannelId) || []);

function handleLeaveClick() {
  if (!props.activeChannelId) return;
  // 确保成员列表可用（转让房主需要）
  loadMembersForChannel(props.activeChannelId);

  if (isOwnerOfActiveChannel.value) {
    showTransferDialog.value = true;
    return;
  }
  showLeaveDialog.value = true;
}

function handleLeaveConfirm() {
  const channelId = props.activeChannelId;
  if (!channelId) return;
  emit("leave-channel", channelId);
}

function handleTransferConfirm(newOwnerUserId: number) {
  const channelId = props.activeChannelId;
  if (!channelId) return;
  emit("transfer-owner-and-leave", { channelId, newOwnerUserId });
}

async function loadMembersForChannel(channelId: string) {
  if (!channelId) return;
  if (membersCache.value.has(channelId) || membersLoading.value.has(channelId)) return;
  const channelIdNum = Number(channelId);
  if (!Number.isFinite(channelIdNum)) return;
  membersLoading.value.add(channelId);
  try {
    const res = await getChannelMembers(channelIdNum);
    membersCache.value.set(channelId, res.items || []);
  } catch {
    membersCache.value.set(channelId, []);
  } finally {
    membersLoading.value.delete(channelId);
  }
}

type PresenceEvent = { userId: number | string; status: string };

function applyPresenceUpdate(event: PresenceEvent) {
  const id = String(event?.userId ?? "");
  if (!id) return;
  const status = String(event?.status ?? "").toUpperCase();
  if (!status) return;

  for (const [channelId, list] of membersCache.value.entries()) {
    if (!list || list.length === 0) continue;
    let changed = false;
    const next = list.map((m) => {
      if (String(m.userId) !== id) return m;
      if (String(m.status || "").toUpperCase() === status) return m;
      changed = true;
      return { ...m, status };
    });
    if (changed) membersCache.value.set(channelId, next);
  }
}

onMounted(async () => {
  const token = localStorage.getItem("token");
  if (!token) return;
  try {
    await ws.connect(token);
    if (!presenceSubscribed) {
      ws.subscribe<PresenceEvent>("/topic/presence", (event) => applyPresenceUpdate(event));
      presenceSubscribed = true;
    }
  } catch {
    // ignore
  }

  await nextTick();
  updateShouldKeepAtBottom();
  if (!listRef.value) return;
  resizeObserver?.disconnect();
  resizeObserver = new ResizeObserver(() => {
    // 右侧信息栏展开/收起会改变宽度，引发消息换行，导致“原本在底部”变成不在底部。
    // 只在用户本来就在底部附近时，自动保持吸底，不干扰用户阅读历史消息。
    if (isHydrating.value) return;
    if (pendingPrepend.value) return;
    if (!shouldKeepAtBottom.value) return;
    scrollToBottomNow();
  });
  resizeObserver.observe(listRef.value);
});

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
    const pinned = pinnedDisplayMessages.value.find((m) => m.id === messageId);
    if (pinned) {
      highlightedPinnedMessageId.value = messageId;
      container.scrollTo({ top: 0, behavior: "smooth" });
      window.setTimeout(() => {
        if (highlightedPinnedMessageId.value === messageId) highlightedPinnedMessageId.value = null;
      }, 1600);
      return;
    }
    toast.error("未加载该消息");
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

  if (!props.activeChannelId) return;
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) return;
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
  if (!props.activeChannelId) {
    pendingReadIds.clear();
    return;
  }
  const channelId = Number(props.activeChannelId);
  if (!Number.isFinite(channelId) || channelId <= 0) {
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

function updateShouldKeepAtBottom() {
  shouldKeepAtBottom.value = isListNearBottom(120);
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

  updateShouldKeepAtBottom();

  // 用户主动滚动时，不再与其“争抢”首屏定位。
  if (pendingInitialPosition && !isListNearBottom(200)) {
    pendingInitialPosition = false;
    stopStickToBottom();
  }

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
      stopStickToBottom();

      // 空房间（无消息）不需要“定位到最新消息”的遮罩
      const shouldShowHydration = len > 0;
      if (shouldShowHydration) {
        isHydrating.value = true;
        if (hydrationTimer) clearTimeout(hydrationTimer);
        hydrationTimer = setTimeout(() => {
          pendingInitialPosition = false;
          isHydrating.value = false;
          hydrationTimer = null;
        }, 1200);
      } else {
        pendingInitialPosition = false;
        isHydrating.value = false;
        if (hydrationTimer) clearTimeout(hydrationTimer);
        hydrationTimer = null;
      }

      scrollToBottom("auto");
      await nextTick();
      setupIntersectionObserver(true);
      if (len > 0) {
        markLatestUnreadAsRead();
        // 首次进入/刷新时，短窗口内持续吸底，避免图片/字体加载导致停在中间位置。
        startStickToBottom(1200);
        isHydrating.value = false;
        if (hydrationTimer) clearTimeout(hydrationTimer);
        hydrationTimer = null;
      }
      return;
    }

    if (hasNewMessages) {
      const isInitialBatch = typeof prevLen === "number" && prevLen === 0 && len > 0;
      if (isInitialBatch) pendingInitialPosition = true;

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
        // 频道首次加载的一批消息：短窗口内持续吸底，避免图片/字体加载把位置“顶回去”。
        startStickToBottom(2000);
        await nextTick();
        setupIntersectionObserver(false);
        markLatestUnreadAsRead();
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
      avatarSeed: author.avatarSeed,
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
  resizeObserver?.disconnect();
  resizeObserver = null;
  if (presenceSubscribed) {
    ws.unsubscribe("/topic/presence");
    presenceSubscribed = false;
  }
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
