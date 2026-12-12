import {
    siFacebook,
    siInstagram,
    siKakaotalk,
    siLine,
    type SimpleIcon,
    siTelegram,
    siTiktok,
    siVk,
    siWechat,
    siWhatsapp,
    siXiaohongshu,
    siYoutube
} from "simple-icons";

export const SOCIAL_PLATFORM_KEYS = [
    "WHATSAPP",
    "TELEGRAM",
    "FACEBOOK",
    "INSTAGRAM",
    "YOUTUBE",
    "TIKTOK",
    "WECHAT",
    "XIAOHONGSHU",
    "DOUYIN",
    "LINE",
    "KAKAOTALK",
    "VK",
    "WEBSITE",
    "OTHER",
] as const;

export type KnownSocialPlatform = (typeof SOCIAL_PLATFORM_KEYS)[number];

export const SOCIAL_BRAND_ICONS: Partial<Record<KnownSocialPlatform, SimpleIcon>> = {
    WHATSAPP: siWhatsapp,
    TELEGRAM: siTelegram,
    FACEBOOK: siFacebook,
    INSTAGRAM: siInstagram,
    YOUTUBE: siYoutube,
    TIKTOK: siTiktok,
    WECHAT: siWechat,
    XIAOHONGSHU: siXiaohongshu,
    DOUYIN: siTiktok,
    LINE: siLine,
    KAKAOTALK: siKakaotalk,
    VK: siVk,
};

export function resolveSocialPlatform(platform: string): KnownSocialPlatform {
    const normalized = platform.trim().toUpperCase();
    return SOCIAL_PLATFORM_KEYS.find((key) => key === normalized) ?? "OTHER";
}

export function isSafeHttpsUrl(rawUrl?: string | null): rawUrl is string {
    if (!rawUrl) return false;
    const trimmed = rawUrl.trim();
    if (!trimmed) return false;
    try {
        const parsed = new URL(trimmed);
        return parsed.protocol === "https:";
    } catch {
        return false;
    }
}