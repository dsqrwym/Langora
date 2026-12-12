"use client"

import {isSafeHttpsUrl, type KnownSocialPlatform, resolveSocialPlatform} from "@/features/site/site-social-platform";
import type {SiteMediaImage, SiteSocialLink} from "@/features/site/site-types";
import {useTranslations} from "next-intl";
import {useEffect, useRef, useState} from "react";
import {showToast, TOAST_DURATION} from "@/lib/toast-manager";
import {
    Popover,
    PopoverContent,
    PopoverDescription,
    PopoverHeader,
    PopoverTitle,
    PopoverTrigger
} from "@/components/ui/popover";
import {Tooltip, TooltipContent, TooltipTrigger} from "@/components/ui/tooltip";
import {Button, buttonVariants} from "@/components/ui/button";
import {SocialPlatformIcon} from "@/components/site/social-platform-icon";
import {Check, Copy} from "lucide-react";

type FooterSocialLinksProps = {
    links: SiteSocialLink[];
}

type ResolvedSocialItem = {
    key: string;
    mode: "link";
    platformKey: KnownSocialPlatform;
    displayName: string;
    href: string;
} | {
    key: string;
    mode: "popover";
    platformKey: KnownSocialPlatform;
    displayName: string;
    handle: string | null;
    qrImage: SiteMediaImage | null;
}

export function FooterSocialLinks({links}: FooterSocialLinksProps) {
    const t = useTranslations("site.social");
    const items: ResolvedSocialItem[] = [];
    for (let index = 0; index < links.length; index++) {
        const link = links[index];
        const platformKey = resolveSocialPlatform(link.platform);
        const displayName = link.label?.trim() || t(`platform.${platformKey}`);
        const key = `${link.platform}-${link.url ?? link.handle ?? link.label ?? index}-${index}`;

        if (isSafeHttpsUrl(link.url)) {
            items.push({
                mode: "link",
                key,
                platformKey,
                displayName,
                href: link.url.trim(),
            });
            continue;
        }

        const cleanedHandle = link.handle?.trim() || null;
        const hasQr = Boolean(link.qrImage?.url?.trim());
        if (cleanedHandle || hasQr) {
            items.push({
                mode: "popover",
                key,
                platformKey,
                displayName,
                handle: cleanedHandle,
                qrImage: link.qrImage,
            })
        }
    }

    if (items.length === 0) {
        return null;
    }

    return <ul
        className="flex flex-wrap items-center gap-2"
        aria-label={t("ariaLabel")}
    >
        {items.map((item) => <li key={item.key}>
            {item.mode === "link"
                ? <SocialContactLinkItem item={item}/>
                : <SocialContactPopoverItem item={item}/>
            }
        </li>)}
    </ul>
}

type SocialContactPopoverItemProps = {
    item: Extract<ResolvedSocialItem, { mode: "popover" }>;
}

function SocialContactPopoverItem({item}: SocialContactPopoverItemProps) {
    const t = useTranslations("site.social");
    const [copied, setCopied] = useState(false);
    const [qrFailed, setQrFailed] = useState(false);
    const timerRef = useRef<ReturnType<typeof setTimeout>>(null);

    useEffect(() => {
        return () => {
            if (timerRef.current) {
                clearTimeout(timerRef.current)
            }
        }
    }, []);

    const qrUrl = item.qrImage?.url?.trim() || null;
    const hasWorkingQr = Boolean(qrUrl) && !qrFailed;

    // qr code + id / qr code / id
    const description = hasWorkingQr && item.handle
        ? t("popover.scanOrCopy")
        : hasWorkingQr
            ? t("popover.scanQr")
            : t("popover.copyHint");

    const handleCopy = async () => {
        if (!item.handle) return;
        try {
            await navigator.clipboard.writeText(item.handle);
            setCopied(true);
            if (timerRef.current) {
                clearTimeout(timerRef.current);
            }
            timerRef.current = setTimeout(() => {
                setCopied(false);
            }, TOAST_DURATION.short);
            showToast({
                type: "success",
                title: t("popover.copiedToast", {name: item.displayName}),
                duration: TOAST_DURATION.short,
            });
        } catch {
            showToast({
                type: "error",
                title: t("popover.copyFailed"),
            });
        }
    }

    return <Popover>
        <Tooltip>
            <TooltipTrigger
                render={
                    <PopoverTrigger
                        render={
                            <Button
                                variant="outline"
                                size="icon-lg"
                                aria-label={t("viewContact", {name: item.displayName})}
                            />
                        }
                    >
                        <SocialPlatformIcon platform={item.platformKey}/>
                    </PopoverTrigger>
                }
            />
            <TooltipContent>
                {item.displayName}
            </TooltipContent>
        </Tooltip>

        <PopoverContent align="start" className="w-64 gap-3 p-3.5">
            <PopoverHeader>
                <PopoverTitle className="flex items-center gap-2">
                    <SocialPlatformIcon platform={item.platformKey} className="size-4 shrink-0"/>
                    <span>{item.displayName}</span>
                </PopoverTitle>
                <PopoverDescription>{description}</PopoverDescription>
            </PopoverHeader>

            {// qr code
                hasWorkingQr && qrUrl &&
                <div className="flex items-center justify-center rounded-md border border-border bg-white p-2">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                        src={qrUrl}
                        alt={item.qrImage?.alt || item.displayName}
                        width={item.qrImage?.width ?? 160}
                        height={item.qrImage?.height ?? 160}
                        loading="lazy"
                        decoding="async"
                        onError={() => setQrFailed(true)}
                        className="size-40 object-contain"
                    />
                </div>
            }

            {// handle id
                item.handle && <div
                    className="flex items-center justify-between gap-2 rounded-md border border-border bg-muted/50 px-2.5 py-1.5">
                <code
                    className="min-w-0 truncate font-mono text-xs text-foreground select-all"
                    dir="ltr"
                >
                    {item.handle}
                </code>
                    <Button
                        type="button"
                        variant="ghost"
                        size="icon-sm"
                        aria-label={copied ? t("popover.copied") : t("popover.copy")}
                        onClick={handleCopy}
                    >
                        {copied
                            ? <Check aria-hidden="true"/>
                            : <Copy aria-hidden="true"/>

                        }
                    </Button>
                </div>
            }
        </PopoverContent>
    </Popover>
}

type SocialContactLinkItemProps = {
    item: Extract<ResolvedSocialItem, { mode: "link" }>;
}

function SocialContactLinkItem({item}: SocialContactLinkItemProps) {
    const t = useTranslations("site.social");
    return <Tooltip>
        <TooltipTrigger
            render={
                <a href={item.href}
                   target="_blank"
                   rel="noopener noreferrer"
                   className={buttonVariants({variant: "outline", size: "icon-lg"})}
                />
            }
        >
            <SocialPlatformIcon platform={item.platformKey}/>
            <span className="sr-only">
                {t("openExternal", {name: item.displayName})}
            </span>
        </TooltipTrigger>
        <TooltipContent>
            {item.displayName}
        </TooltipContent>
    </Tooltip>
}
