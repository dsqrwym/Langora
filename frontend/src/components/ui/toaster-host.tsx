"use client";

import * as React from "react";
import {Toaster, type ToasterProps} from "sonner";
import {
    CircleCheckIcon,
    InfoIcon,
    Loader2Icon,
    OctagonXIcon,
    TriangleAlertIcon,
} from "lucide-react";
import {useResolvedTheme} from "@/lib/theme";

type ToasterHostProps = {
    dir?: ToasterProps["dir"];
}

export function ToasterHost({dir}: ToasterHostProps) {
    const resolvedTheme = useResolvedTheme();

    return (
        <Toaster
            theme={resolvedTheme}
            dir={dir}
            className="toaster group"
            icons={{
                success: <CircleCheckIcon className="size-4 text-emerald-600 dark:text-emerald-400"/>,
                info: <InfoIcon className="size-4 text-primary"/>,
                warning: <TriangleAlertIcon className="size-4 text-amber-600 dark:text-amber-400"/>,
                error: <OctagonXIcon className="size-4 text-destructive"/>,
                loading: <Loader2Icon className="size-4 animate-spin text-muted-foreground"/>,
            }}
            style={
                {
                    "--normal-bg": "var(--popover)",
                    "--normal-text": "var(--popover-foreground)",
                    "--normal-border": "var(--border)",
                    "--border-radius": "var(--radius)",
                } as React.CSSProperties
            }
            toastOptions={{
                classNames: {
                    toast: "cn-toast font-sans shadow-lg",
                    title: "text-sm font-medium",
                    description: "text-xs text-muted-foreground",
                },
            }}
        />
    );
}