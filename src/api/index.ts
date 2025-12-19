const API_BASE_URL = "http://localhost:8080";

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
  visibility?: "PUBLIC" | "PRIVATE";
  displayName?: string;
  myRole?: string;
  memberCount?: number;
  isHidden?: boolean;
}

export interface ApiUser {
  id: number;
  name: string;
  avatarUrl?: string;
  title?: string;
  status: "ONLINE" | "IDLE" | "DND" | "OFFLINE";
}

export interface ApiMessage {
  id: number;
  channelId: number;
  author: ApiUser;
  content: string;
  replyTo?: {
    id: number;
    authorName?: string;
    contentPreview?: string;
    deleted?: boolean;
  } | null;
  createdAt: string;
  editedAt?: string;
  readCount?: number;
  isReadByMe?: boolean;
  tempId?: string;
}

export interface MessageReadByItem {
  userId: number;
  userName: string;
  avatarUrl: string;
  readAt: string;
}

export interface MessageReadByResponse {
  items: MessageReadByItem[];
}

export interface ChannelMemberItem {
  userId: number;
  userName: string;
  avatarUrl: string;
  title?: string;
  role?: string;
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
  title: string;
}

export interface UserSearchResponse {
  items: UserSearchItem[];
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
  usageCount: number;
}

export interface ApiInviteUsage {
  userId: number;
  userName: string;
  avatarUrl?: string;
  usedAt: string;
}

export interface InviteUsagesResponse {
  items: ApiInviteUsage[];
}

export async function createChannelInvite(channelId: number): Promise<ApiChannelInvite> {
  const res = await authenticatedFetch(`${API_BASE_URL}/channels/${channelId}/invites`, {
    method: "POST",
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
