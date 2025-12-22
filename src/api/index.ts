const env = (import.meta as any).env || {};
const API_BASE_URL = env.VITE_API_BASE_URL || (env.DEV ? "http://localhost:8080" : "/api");

// 获取 token
function getToken(): string | null {
  return localStorage.getItem("token");
}

async function extractApiError(res: Response): Promise<string> {
  if (res.status === 401) return "登录已过期，请重新登录";

  const bodyText = await res.text();
  if (!bodyText) return `请求失败（${res.status}）`;

  try {
    const data = JSON.parse(bodyText) as { message?: string; error?: string; detail?: string };
    return data.message || data.detail || data.error || `请求失败（${res.status}）`;
  } catch {
    return bodyText;
  }
}

// 创建带认证的 fetch 请求
async function authenticatedFetch(url: string, options: RequestInit = {}): Promise<Response> {
  const token = getToken();
  const headers = new Headers(options.headers);
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  return fetch(url, { ...options, headers });
}

export interface ApiChannel {
  id: number;
  name: string;
  type: string;
  topic?: string;
  createdAt?: string;
  visibility?: "PUBLIC" | "PRIVATE";
  displayName?: string;
  myRole?: string;
  memberCount?: number;
  isHidden?: boolean;
  slowModeSeconds?: number;
}

export interface ApiUser {
  id: number;
  name: string;
  avatarUrl?: string;
  avatarSeed?: string;
  title?: string;
  status: "ONLINE" | "IDLE" | "DND" | "OFFLINE";
}

export interface ApiMessage {
  id: number;
  channelId: number;
  author: ApiUser;
  content: string;
  announcement?: boolean;
  replyTo?: {
    id: number;
    authorName?: string;
    contentPreview?: string;
    deleted?: boolean;
  } | null;
  createdAt: string;
  editedAt?: string;
  revoked?: boolean;
  revokedAt?: string;
  revokedReason?: string;
  pinned?: boolean;
  pinnedAt?: string;
  readCount?: number;
  isReadByMe?: boolean;
  tempId?: string;
}

export interface MessageReadByItem {
  userId: number;
  userName: string;
  avatarUrl: string;
  avatarSeed?: string;
  readAt: string;
}

export interface MessageReadByResponse {
  items: MessageReadByItem[];
}

export interface ChannelMemberItem {
  userId: number;
  userName: string;
  avatarUrl: string;
  avatarSeed?: string;
  title?: string;
  role?: string;
  status?: string;
}

export interface ChannelMembersResponse {
  items: ChannelMemberItem[];
}

export interface UnreadCountItem {
  channelId: number;
  unreadCount: number;
}

export interface UnreadCountsResponse {
  items: UnreadCountItem[];
  total?: number;
}

export interface MessageListResponse {
  items: ApiMessage[];
  hasMore: boolean;
}

export interface UserSearchItem {
  id: number;
  name: string;
  email: string;
  avatarUrl: string;
  avatarSeed?: string;
  title: string;
}

export interface UserSearchResponse {
  items: UserSearchItem[];
}

export interface UpdateAvatarSeedResponse {
  avatarSeed: string;
}

export async function updateMyAvatarSeed(seed?: string): Promise<UpdateAvatarSeedResponse> {
  const res = await authenticatedFetch(`${API_BASE_URL}/users/me/avatar-seed`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ seed }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function deletePublicChannelAnnouncement(
  channelId: number,
  messageId: number
): Promise<void> {
  if (!Number.isFinite(channelId) || channelId <= 0) return;
  if (!Number.isFinite(messageId) || messageId <= 0) return;
  const res = await authenticatedFetch(
    `${API_BASE_URL}/admin/public-channels/${channelId}/announcements/${messageId}`,
    { method: "DELETE" }
  );
  if (!res.ok) throw new Error(await extractApiError(res));
}

// 获取频道列表
export async function getChannels(): Promise<ApiChannel[]> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

// 获取频道消息
export async function getChannelMessages(
  channelId: number,
  limit: number = 50
): Promise<MessageListResponse> {
  if (!Number.isFinite(channelId) || channelId <= 0) return { items: [], hasMore: false };
  const res = await authenticatedFetch(
    `${API_BASE_URL}/channels/${channelId}/messages?limit=${limit}`
  );
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function markMessageAsRead(messageId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/messages/${messageId}/read`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function markMessagesAsRead(
  channelId: number,
  messageIds: number[]
): Promise<void> {
  if (messageIds.length === 0) return;
  const res = await authenticatedFetch(
    `${API_BASE_URL}/channels/${channelId}/messages/mark-read`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ messageIds }),
    }
  );
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function getMessageReadBy(messageId: number): Promise<MessageReadByResponse> {
  const res = await authenticatedFetch(`${API_BASE_URL}/messages/${messageId}/read-by`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function getChannelMembers(channelId: number): Promise<ChannelMembersResponse> {
  if (!Number.isFinite(channelId) || channelId <= 0) return { items: [] };
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/members`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function getUnreadCounts(): Promise<UnreadCountsResponse> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/unread-counts`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export interface CreateChannelRequest {
  name?: string;
  topic?: string;
  visibility: "PUBLIC" | "PRIVATE";
  memberIds?: number[];
}

export async function createChannel(req: CreateChannelRequest): Promise<ApiChannel> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(req),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function updateChannelTopic(channelId: number, topic: string): Promise<ApiChannel> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/topic`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ topic }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function deletePrivateRoom(channelId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}`, {
    method: "DELETE",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function createDm(peerUserId: number): Promise<ApiChannel> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/dm`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ peerUserId }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function clearDmConversation(channelId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/dm/clear`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function hideDmConversation(channelId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/dm/hide`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function leaveChannel(channelId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/leave`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function transferChannelOwner(channelId: number, newOwnerUserId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/transfer-owner`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ newOwnerUserId }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function searchUsers(query: string): Promise<UserSearchResponse> {
  const qs = new URLSearchParams();
  qs.set("query", query);
  const res = await authenticatedFetch(`${API_BASE_URL}/users?${qs.toString()}`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

// 发送消息
// 发送消息使用 WebSocket：`/app/chat/{channelId}`（见 `src/composables/useWebSocket.ts`）

// ===== 邀请码相关 API =====

export interface ApiChannelInvite {
  id: number;
  code: string;
  createdByUserId: number;
  createdByUserName: string;
  createdAt: string;
  expiresAt?: string | null;
  status?: string | null;
  usageCount: number;
}

export interface ApiInviteUsage {
  userId: number;
  userName: string;
  avatarUrl?: string;
  avatarSeed?: string;
  usedAt: string;
}

export interface InviteUsagesResponse {
  items: ApiInviteUsage[];
}

export async function createChannelInvite(
  channelId: number,
  expiresInDays?: number
): Promise<ApiChannelInvite> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/invites`, {
    method: "POST",
    ...(expiresInDays != null
      ? {
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ expiresInDays }),
        }
      : {}),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function getChannelInvites(channelId: number): Promise<ApiChannelInvite[]> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/invites`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function revokeChannelInvite(channelId: number, inviteId: number): Promise<void> {
  const res = await authenticatedFetch(
    `${API_BASE_URL}/channels/${channelId}/invites/${inviteId}`,
    { method: "DELETE" }
  );
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function getInviteUsages(
  channelId: number,
  inviteId: number
): Promise<InviteUsagesResponse> {
  const res = await authenticatedFetch(
    `${API_BASE_URL}/channels/${channelId}/invites/${inviteId}/usages`
  );
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function joinByInviteCode(code: string): Promise<ApiChannel> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/join/${code}`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

// ===== 公共频道（广场）治理 API =====

export interface PinnedMessagesResponse {
  items: ApiMessage[];
}

export async function getPinnedMessages(channelId: number): Promise<PinnedMessagesResponse> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/pinned-messages`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function pinMessage(channelId: number, messageId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/channels/${channelId}/pins/${messageId}`, {
    method: "POST",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function unpinMessage(channelId: number, messageId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/channels/${channelId}/pins/${messageId}`, {
    method: "DELETE",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function revokeMessage(messageId: number, reason?: string): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/messages/${messageId}/revoke`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason: reason || "" }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function reportMessage(messageId: number, reason: string): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/messages/${messageId}/reports`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export interface PublicChannelSettings {
  slowModeSeconds: number;
}

export async function getPublicChannelSettings(channelId: number): Promise<PublicChannelSettings> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/public-channels/${channelId}/settings`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function updatePublicChannelSettings(
  channelId: number,
  slowModeSeconds: number
): Promise<PublicChannelSettings> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/public-channels/${channelId}/settings`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ slowModeSeconds }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function mutePublicChannelUser(
  channelId: number,
  userId: number,
  durationMinutes: number,
  reason?: string
): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/public-channels/${channelId}/mutes`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ userId, durationMinutes, reason: reason || "" }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function deletePublicChannel(channelId: number): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/public-channels/${channelId}`, {
    method: "DELETE",
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}

export async function publishPublicAnnouncement(
  channelId: number,
  content: string,
  pin?: boolean
): Promise<ApiMessage> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/public-channels/${channelId}/announcements`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content, pin: Boolean(pin) }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export interface AdminMessageReportItem {
  id: number;
  channelId: number;
  messageId: number;
  messagePreview: string;
  authorName: string;
  reportedByUserId: number;
  reportedByUserName: string;
  reason: string;
  createdAt: string;
}

export interface AdminMessageReportsResponse {
  items: AdminMessageReportItem[];
}

export async function listAdminMessageReports(channelId?: number): Promise<AdminMessageReportsResponse> {
  const qs = new URLSearchParams();
  if (channelId != null) qs.set("channelId", String(channelId));
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/message-reports?${qs.toString()}`);
  if (!res.ok) throw new Error(await extractApiError(res));
  return res.json();
}

export async function resolveAdminMessageReport(reportId: number, note?: string): Promise<void> {
  const res = await authenticatedFetch(`${API_BASE_URL}/admin/message-reports/${reportId}/resolve`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ note: note || "" }),
  });
  if (!res.ok) throw new Error(await extractApiError(res));
}
