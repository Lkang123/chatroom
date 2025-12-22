const env = (import.meta as any).env || {};
const API_BASE_URL = env.VITE_API_BASE_URL || (env.DEV ? "http://localhost:8080" : "/api");

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  user: {
    id: number;
    name: string;
    email: string;
    role?: "ADMIN" | "USER";
    avatarUrl: string;
    avatarSeed: string;
    title: string;
  };
}

export interface UserInfo {
  id: number;
  name: string;
  email: string;
  role?: "ADMIN" | "USER";
  avatarUrl: string;
  avatarSeed: string;
  title: string;
}

export interface PasswordResetAppealResponse {
  message: string;
}

function extractErrorMessage(status: number, bodyText: string): string {
  if (status === 401) return "邮箱或密码错误";
  if (status === 404) return "邮箱未注册，请先注册";
  if (!bodyText) return "请求失败，请重试";

  try {
    const data = JSON.parse(bodyText) as { message?: string; error?: string; detail?: string };
    return data.message || data.detail || data.error || "请求失败，请重试";
  } catch {
    return bodyText;
  }
}

// 登录
export async function login(request: LoginRequest): Promise<LoginResponse> {
  const res = await fetch(`${API_BASE_URL}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
  });
  if (!res.ok) {
    const bodyText = await res.text();
    throw new Error(extractErrorMessage(res.status, bodyText));
  }
  return res.json();
}

// 注册
export async function register(request: RegisterRequest): Promise<LoginResponse> {
  const res = await fetch(`${API_BASE_URL}/auth/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(request),
  });
  if (!res.ok) {
    const bodyText = await res.text();
    throw new Error(extractErrorMessage(res.status, bodyText));
  }
  return res.json();
}

// 申诉找回
export async function requestPasswordResetAppeal(email: string, reason?: string): Promise<PasswordResetAppealResponse> {
  const res = await fetch(`${API_BASE_URL}/auth/password-reset-appeals`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, reason }),
  });
  if (!res.ok) {
    const bodyText = await res.text();
    throw new Error(extractErrorMessage(res.status, bodyText));
  }
  return res.json();
}

// 获取当前用户信息
export async function getCurrentUser(): Promise<UserInfo> {
  const token = localStorage.getItem("token");
  if (!token) {
    throw new Error("未登录");
  }
  const res = await fetch(`${API_BASE_URL}/auth/me`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) {
    if (res.status === 401 || res.status === 403) throw new Error("登录已过期，请重新登录");
    const bodyText = await res.text();
    throw new Error(extractErrorMessage(res.status, bodyText));
  }
  return res.json();
}

// 退出登录
export async function logout(): Promise<void> {
  const token = localStorage.getItem("token");
  if (!token) return;
  const res = await fetch(`${API_BASE_URL}/auth/logout`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) {
    const bodyText = await res.text();
    throw new Error(extractErrorMessage(res.status, bodyText));
  }
}
