export {}

type TurnstileApi = {
    render: (container: HTMLElement, options: Record<string, unknown>) => string;
    reset: (widgetId: string) => void;
    remove: (widgetId: string) => void;
    getResponse: (widgetId: string) => string | undefined;
}

export type RenderTurnstileOptions = {
    siteKey: string;
    action: string;
    language?: string;
    theme?: "light" | "dark" | "auto";
    onSuccess: (token: string) => void;
    onExpired: () => void;
    onError: () => void;
}

declare global {
    interface Window {
        turnstile?: TurnstileApi;
    }
}

const SCRIPT_SRC = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";

let loading: Promise<void> | null = null;

/** render=explicit：禁止脚本自动渲染，widget */
function loadTurnstile(): Promise<void> {
    if (window.turnstile) return Promise.resolve();

    loading ??= new Promise<void>((resolve, reject) => {
        const script = document.createElement("script");
        script.src = SCRIPT_SRC;
        script.async = true;
        script.defer = true;
        script.onload = () => resolve();
        script.onerror = () => {
            loading = null; // 失败允许重试
            reject(new Error("Turnstile script failed to load"));
        };
        document.head.appendChild(script);
    });

    return loading;
}

/** 渲染 widget，返回 widgetId */
export async function renderTurnstile(
    container: HTMLElement,
    {siteKey, action, language, theme, onSuccess, onExpired, onError}: RenderTurnstileOptions,
): Promise<string> {
    await loadTurnstile();
    return window.turnstile!.render(container, {
        sitekey: siteKey,
        action,
        theme: theme ?? "auto",
        language: language?.toLowerCase() ?? "auto",
        callback: onSuccess,
        "expired-callback": onExpired,
        "error-callback": onError,
    });
}

export function resetTurnstile(widgetId: string): void {
    try {
        window.turnstile?.reset(widgetId);
    } catch {
        // widget 已失效时忽略
    }
}

export function removeTurnstile(widgetId: string): void {
    try {
        window.turnstile?.remove(widgetId);
    } catch {
        // 已经不存在了，忽略
    }
}