import {type KnownSocialPlatform, SOCIAL_BRAND_ICONS} from "@/features/site/site-social-platform";
import {Globe, Link2} from "lucide-react";

export function SocialPlatformIcon({platform, className}: {
    platform: KnownSocialPlatform;
    className?: string;
}) {
    if (platform === "WEBSITE") {
        return <Globe className={className} aria-hidden="true"/>
    }

    const icon = SOCIAL_BRAND_ICONS[platform];
    if (icon) {
        return <svg
            viewBox="0 0 24 24"
            fill="currentColor"
            //fill={`#${icon.hex}`}
            aria-hidden="true"
            className={className}
        >
            <path d={icon.path}/>
        </svg>
    }

    return <Link2 className={className} aria-hidden="true"/>
}
