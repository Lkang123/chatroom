import type { Channel, MediaFile, Message, User } from "./types";

export const currentUserId = "u1";

export const users: User[] = [
  {
    id: "u1",
    name: "Alex Chen",
    avatarColor: "#38bdf8",
    avatarUrl: "https://images.pexels.com/photos/614810/pexels-photo-614810.jpeg",
    status: "online",
    title: "Frontend Engineer"
  },
  {
    id: "u2",
    name: "Mia Zhao",
    avatarColor: "#a855f7",
    avatarUrl: "https://images.pexels.com/photos/733872/pexels-photo-733872.jpeg",
    status: "online",
    title: "Product Designer"
  },
  {
    id: "u3",
    name: "Leo Wang",
    avatarColor: "#f97316",
    avatarUrl: "https://images.pexels.com/photos/2379004/pexels-photo-2379004.jpeg",
    status: "idle",
    title: "Backend Engineer"
  },
  {
    id: "u4",
    name: "Sophia Li",
    avatarColor: "#22c55e",
    avatarUrl: "https://images.pexels.com/photos/774909/pexels-photo-774909.jpeg",
    status: "dnd",
    title: "QA Lead"
  },
  {
    id: "u5",
    name: "Ethan Wu",
    avatarColor: "#e11d48",
    avatarUrl: "https://images.pexels.com/photos/614810/pexels-photo-614810.jpeg",
    status: "offline",
    title: "DevOps"
  }
];

export const channels: Channel[] = [
  {
    id: "c-general",
    name: "general",
    type: "text",
    category: "Public Channels",
    topic: "公告、每日站会和日常闲聊",
    unreadCount: 3
  },
  {
    id: "c-frontend",
    name: "frontend",
    type: "text",
    category: "Public Channels",
    topic: "前端讨论、界面评审和性能优化小技巧",
    unreadCount: 0
  },
  {
    id: "c-design",
    name: "design-system",
    type: "text",
    category: "Public Channels",
    topic: "设计 Token、组件库和交互体验模式",
    isMuted: true
  },
  {
    id: "c-dm-mia",
    name: "Mia Zhao",
    type: "dm",
    category: "Direct Messages",
    topic: "交接与原型讨论"
  },
  {
    id: "c-dm-leo",
    name: "Leo Wang",
    type: "dm",
    category: "Direct Messages",
    topic: "API 约定与调试问题"
  }
];

const now = new Date();
const minutesAgo = (m: number) => new Date(now.getTime() - m * 60_000).toISOString();

export const messages: Message[] = [
  {
    id: "m1",
    channelId: "c-general",
    authorId: "u2",
    content: "早上好～今天 standup 我会分享新的聊天室原型 ✨",
    createdAt: minutesAgo(45)
  },
  {
    id: "m2",
    channelId: "c-general",
    authorId: "u3",
    content: "太好了，我这边也准备了实时消息的 demo，可以一起看下。",
    createdAt: minutesAgo(44)
  },
  {
    id: "m3",
    channelId: "c-general",
    authorId: "u1",
    content: "Nice，今天可以先把 UI 版本敲定下来 👀",
    createdAt: minutesAgo(40),
    isMine: true
  },
  {
    id: "m4",
    channelId: "c-general",
    authorId: "u1",
    content: "记得大家在 mock 数据里多放点内容，看起来会更真实。",
    createdAt: minutesAgo(39),
    isMine: true,
    isContinuation: true
  },
  {
    id: "m5",
    channelId: "c-general",
    authorId: "u2",
    content: "我会参考 Slack / Discord 的布局，做一点玻璃拟态的感觉～",
    createdAt: minutesAgo(37)
  },
  {
    id: "m6",
    channelId: "c-general",
    authorId: "u4",
    content: "记得颜色和对比度要注意下可访问性 👍",
    createdAt: minutesAgo(36)
  },
  {
    id: "m7",
    channelId: "c-frontend",
    authorId: "u1",
    content: "我打算用 Vue 3 + Vite + Tailwind 来搭这个聊天室。",
    createdAt: minutesAgo(20),
    isMine: true
  },
  {
    id: "m8",
    channelId: "c-frontend",
    authorId: "u3",
    content: "可以顺便做下 message 分组样式，比如连续发送隐藏头像那种。",
    createdAt: minutesAgo(19)
  },
  {
    id: "m9",
    channelId: "c-design",
    authorId: "u2",
    content: "我在 Figma 更新了一版 token，背景/边框/阴影都统一了一下。",
    createdAt: minutesAgo(12)
  },
  {
    id: "m10",
    channelId: "c-dm-mia",
    authorId: "u2",
    content: "有空帮我看下 chat input 的交互吗？想确认下表情和附件的优先级。",
    createdAt: minutesAgo(6)
  },
  {
    id: "m11",
    channelId: "c-dm-mia",
    authorId: "u1",
    content: "当然，等我把主布局写完就过来～",
    createdAt: minutesAgo(5),
    isMine: true
  }
];

export const mediaFiles: MediaFile[] = [
  {
    id: "f1",
    name: "chatroom-wireframe.png",
    size: "1.2 MB",
    type: "image",
    uploadedAt: minutesAgo(120),
    authorId: "u2"
  },
  {
    id: "f2",
    name: "message-grouping-spec.pdf",
    size: "860 KB",
    type: "file",
    uploadedAt: minutesAgo(200),
    authorId: "u4"
  },
  {
    id: "f3",
    name: "typing-indicator.mov",
    size: "3.4 MB",
    type: "video",
    uploadedAt: minutesAgo(300),
    authorId: "u3"
  }
];

export const groupInfo = {
  name: "产品聊天室",
  description:
    "一个用于产品、设计和工程团队协作的聊天室原型，支持频道、私信、在线成员和多媒体预览等功能。",
  createdAt: "2024-09-12T09:00:00.000Z"
};

