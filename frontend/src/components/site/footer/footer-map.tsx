"use client"

import {useTranslations} from "next-intl";
import {useState} from "react";
import {cn} from "cn";
import {Button} from "@/components/ui/button";
import {ExternalLink, MapIcon, MapPin} from "lucide-react";

type FooterMapProps = {
    schoolName: string;
    mapUrl: string | null;
    embedUrl: string | null;
    locationLabel: string | null;
    className?: string;
}

export function FooterMap({schoolName, mapUrl, embedUrl, locationLabel, className}: FooterMapProps) {
    const t = useTranslations("site.footer.map");
    const [mapLoaded, setMapLoaded] = useState(false);

    if (!mapUrl && !embedUrl) {
        return null;
    }

    return <section
        aria-labelledby="footer-map-heading"
        className={cn("flex flex-col gap-3", className)}
    >
        <h2
            id="footer-map-heading"
            className="sr-only md:not-sr-only  text-xs font-semibold tracking-wider text-foreground uppercase text-start"
        >
            {t("title")}
        </h2>

        <div className="flex flex-col overflow-hidden rounded-lg border border-border bg-card">

            { /* Map card */
                embedUrl && <div className="relative h-36 w-full bg-muted/40">
                    {mapLoaded
                        ? <iframe
                            src={embedUrl}
                            title={t("iframeTitle", {schoolName})}
                            loading="lazy"
                            referrerPolicy="strict-origin-when-cross-origin"
                            sandbox="allow-scripts allow-same-origin allow-popups"
                            className="size-full border-0"
                        />
                        : <div
                            className="flex size-full flex-col items-center justify-center gap-2.5 bg-[linear-gradient(to_right,var(--border)_1px,transparent_1px),linear-gradient(to_bottom,var(--border)_1px,transparent_1px)] bg-size-[20px_20px] p-4">
                            <MapPin aria-hidden="true" className="size-5 text-muted-foreground"/>

                            <Button
                                type="button"
                                variant="outline"
                                size="sm"
                                onClick={() => setMapLoaded(true)}
                            >
                                <MapIcon data-icon="inline-start" aria-hidden="true"/>
                                {t("loadMap")}
                            </Button>
                        </div>
                    }
                </div>
            }

            { /* Location label or open map url */
                (locationLabel || mapUrl) && (
                    <div
                        className={cn(embedUrl
                            ? "flex items-center justify-between gap-2 border-t border-border px-3 py-2.5"
                            : "flex flex-col gap-3 p-3.5",
                        )}
                    >
                        {locationLabel && (
                            <span className="min-w-0 truncate text-xs text-muted-foreground">
                                {locationLabel}
                            </span>
                        )}

                        {mapUrl && (
                            <a
                                href={mapUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                // 当有 embedUrl 但无 locationLabel 时用 ms-auto 推到行尾，避免写空占位
                                className={cn(
                                    "inline-flex shrink-0 items-center gap-1 rounded-sm text-xs font-medium text-foreground transition-colors hover:text-primary focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50",
                                    embedUrl && !locationLabel && "ms-auto",
                                )}
                            >
                                <span>{t("openExternal")}</span>
                                <ExternalLink aria-hidden="true" className="size-3.5 shrink-0"/>
                            </a>
                        )}
                    </div>
                )}
        </div>
    </section>
}
