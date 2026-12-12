import {LOGIN_PHOTOS} from "@/features/auth/login-photos-generated";
import {toInlineScriptWithArgs} from "@/lib/inline-script";

/** with no- prefix means silent, only for screen readers  */
const SILENT_PREFIX = "no-";
export const LOGIN_PHOTO_ID = "login-photo";
export const LOGIN_QUOTE_BODY_ROLE = "quote-body";

/** src/app/[lang]/admin/login/page.tsx figure lg:block */
export const LOGIN_PHOTO_VISIBLE_MEDIA = "(min-width: 64rem)";

export type LoginPhotoQuote = {
    original: string;
    translation: string;
    source: string;
};

export type LoginPhotoRender = {
    id: string;
    src: string;
    /** build-time depth map */
    depthSrc: string;
    alt: string;
    /** will be null when starts with "no-" or missing dictionary key  */
    quote?: LoginPhotoQuote | null;
    /** index in the sequence of photos with quotes, -1 for none */
    quoteIndex: number;
};

export function buildLoginPhotos(quotes: Record<string, LoginPhotoQuote>): LoginPhotoRender[] {
    let quoteIndex = 0;

    return LOGIN_PHOTOS.map((photo) => {
        const entry = quotes[photo.id] ?? null;
        const visible = photo.id.startsWith(SILENT_PREFIX) ? null : entry;

        return {
            id: photo.id,
            src: photo.src,
            depthSrc: photo.depthSrc,
            alt: entry ? [entry.original, entry.translation].filter(Boolean).join("\n") : "",
            quote: visible,
            quoteIndex: visible ? quoteIndex++ : -1,
        };
    });
}

/**
 * First frame inline script. Runs while the HTML is still parsing, before React hydrates and before first paint, so there is no grey-box flash.
 */
function bootstrapLoginPhoto({id, photos, quoteBodyRole, visibleMedia}: {
    id: string,
    photos: readonly Pick<LoginPhotoRender, "src" | "alt" | "depthSrc" | "quoteIndex">[],
    quoteBodyRole: string
    visibleMedia: string
}): void {
    try {
        const image = document.getElementById(id) as HTMLImageElement | null;
        if (!image || photos.length === 0) return;

        const photo = photos[Math.floor(Math.random() * photos.length)];
        if (!photo) return;

        // before <img-auto-parallax> loaded they don't have src and art
        image.setAttribute("src", photo.src);
        image.setAttribute("alt", photo.alt);
        image.setAttribute("src-depth", photo.depthSrc);

        /* there are no longer img element */
        if (window.matchMedia(visibleMedia).matches) {
            const preload = document.createElement("link");
            preload.rel = "preload";
            preload.as = "image";
            preload.href = photo.src;
            preload.setAttribute("fetchpriority", "high");
            document.head.append(preload);
        }

        const figure = image.closest("figure");
        if (figure) {
            figure.style.backgroundImage = `url("${photo.src}")`;
        }

        const cards = figure?.querySelectorAll<HTMLElement>(`[data-role="${quoteBodyRole}"]`);
        cards?.forEach((card, index) => {
            card.hidden = index !== photo.quoteIndex;
        });
    } catch {
    }
}

export function buildLoginPhotoScript(photos: readonly LoginPhotoRender[]): string {
    if (photos.length === 0) return "";
    const slim = photos.map(({src, alt, depthSrc, quoteIndex}) => ({src, alt, depthSrc, quoteIndex}));

    return toInlineScriptWithArgs(bootstrapLoginPhoto, {
        id: LOGIN_PHOTO_ID,
        photos: slim,
        quoteBodyRole: LOGIN_QUOTE_BODY_ROLE,
        visibleMedia: LOGIN_PHOTO_VISIBLE_MEDIA,
    });
}
