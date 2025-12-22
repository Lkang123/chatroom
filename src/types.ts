export type PresenceStatus = "online" | "idle" | "dnd" | "offline";

export interface User {
  id: string;
  name: string;
  avatarColor: string;
  avatarUrl?: string;
  avatarSeed?: string;
  status: PresenceStatus;
  title?: string;
}

export type ChannelType = "text" | "dm";

export interface Channel {
  id: string;
  name: string;
  type: ChannelType;
  category?: "Public Channels" | "Private Rooms" | "Direct Messages";
  topic?: string;
  createdAt?: string;
  unreadCount?: number;
  isMuted?: boolean;
  visibility?: "PUBLIC" | "PRIVATE";
  myRole?: string;
  memberCount?: number;
  isHidden?: boolean;
  slowModeSeconds?: number;
}

export interface Message {
  id: string;
  channelId: string;
  authorId: string;
  content: string;
  announcement?: boolean;
  revoked?: boolean;
  revokedAt?: string;
  revokedReason?: string;
  pinned?: boolean;
  pinnedAt?: string;
  replyTo?: {
    id: string;
    authorName?: string;
    contentPreview?: string;
    deleted?: boolean;
  } | null;
  createdAt: string;
  isMine?: boolean;
  isContinuation?: boolean;
  readCount?: number;
  isReadByMe?: boolean;
  tempId?: string;
}

export interface MessageReadInfo {
  userId: string;
  userName: string;
  avatarUrl?: string;
  avatarSeed?: string;
  readAt: string;
}

export interface TypingEvent {
  channelId: string;
  userId: string;
  userName: string;
  isTyping: boolean;
}

export interface ReadReceiptEvent {
  channelId: string;
  messageId: string;
  readCount: number;
}

export interface MediaFile {
  id: string;
  name: string;
  size: string;
  type: "image" | "video" | "file";
  uploadedAt: string;
  authorId: string;
}

export interface ChannelInvite {
  id: string;
  code: string;
  createdByUserId: string;
  createdByUserName: string;
  createdAt: string;
  usageCount: number;
}

export interface InviteUsage {
  userId: string;
  userName: string;
  avatarUrl?: string;
  avatarSeed?: string;
  usedAt: string;
}
