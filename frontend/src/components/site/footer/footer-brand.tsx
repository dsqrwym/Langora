import type {SiteMediaImage, SiteSocialLink} from "@/features/site/site-types";
import {cn} from "cn";
import {Link} from "@/i18n/navigation";
import {SiteLogoMark} from "@/components/site/site-logo-mark";
import {FooterSocialLinks} from "@/components/site/footer/footer-social-links";

type FooterBrandProps = {
    schoolName: string;
    logo: SiteMediaImage | null;
    tagline: string | null;
    socialLinks: SiteSocialLink[];
    className?: string;
}

export function FooterBrand({schoolName, logo, tagline, socialLinks, className}: FooterBrandProps) {
    const cleanTagline = tagline?.trim() || null;

    return <div
        // column logo + schoolName + tagline + socialLinks
        className={cn("flex flex-col gap-4", className)}>
        <Link
            href="/"
            className="inline-flex w-fit max-w-full items-center gap-2.5 rounded-md font-bold tracking-tight text-foreground outline-none transition-opacity hover:opacity-90 focus-visible:ring-2 focus-visible:ring-ring/50"
        >
            <SiteLogoMark logo={logo} variant="footer"/>
            <span className="min-w-0 text-base leading-snug wrap-break-word">
                    {schoolName}
                </span>
        </Link>

        {cleanTagline && (
            <p className="max-w-sm text-sm leading-relaxed text-muted-foreground text-pretty text-start">
                {cleanTagline}
            </p>
        )}

        <FooterSocialLinks links={socialLinks}/>
    </div>
}
