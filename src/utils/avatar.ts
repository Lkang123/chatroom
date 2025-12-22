import { createAvatar } from "@dicebear/core";
import { avataaars } from "@dicebear/collection";

export type AvatarUserLike = {
  id?: string | number;
  name?: string;
  email?: string;
  avatarUrl?: string | null;
  avatarSeed?: string | null;
};

const avatarCache = new Map<string, string>();

export function normalizeAvatarSeed(user: AvatarUserLike | null | undefined): string {
  const seed = user?.avatarSeed?.trim();
  if (seed) return seed;
  if (user?.id != null) return String(user.id);
  if (user?.email) return user.email;
  if (user?.name) return user.name;
  return "user";
}

export function getDicebearAvatarDataUri(seed: string, size: number = 64): string {
  const key = `${seed}|${size}|avataaars`;
  const cached = avatarCache.get(key);
  if (cached) return cached;

  const svg = createAvatar(avataaars, {
    seed,
    size,
    backgroundColor: ["b6e3f4", "c0aede", "d1d4f9", "ffd5dc", "ffdfbf"],
  }).toString();

  const uri = `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;

  avatarCache.set(key, uri);
  return uri;
}

export function getUserAvatarSrc(user: AvatarUserLike | null | undefined, size: number = 64): string {
  const seed = normalizeAvatarSeed(user);
  return getDicebearAvatarDataUri(seed, size);
}
