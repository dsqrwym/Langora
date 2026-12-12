import {Separator} from "@/components/ui/separator";
import {FooterBottomBar} from "@/components/site/footer/footer-bottom-bar";
import {FooterBrand} from "@/components/site/footer/footer-brand";
import type {SiteContactInfo, SiteLocation, SiteMediaImage, SiteSocialLink} from "@/features/site/site-types";
import {FooterNav} from "@/components/site/footer/footer-nav";
import {FooterContact} from "@/components/site/footer/footer-contact";
import type {SupportedLanguage} from "@/i18n/routing";
import {buildOsmEmbedUrl, formatLocationLabel, hasCoordinates, resolveMapUrl} from "@/lib/format/address";
import {FooterMap} from "@/components/site/footer/footer-map";

type SiteFooterProps = {
    schoolName: string;
    footerText: string | null;
    logo: SiteMediaImage | null;
    tagline: string | null;
    socialLinks: SiteSocialLink[];
    contact: SiteContactInfo;
    officeHours: string | null;
    locale: SupportedLanguage;
    location: SiteLocation;
}

export function SiteFooter(
    {
        schoolName,
        footerText,
        logo,
        tagline,
        socialLinks,
        contact,
        officeHours,
        locale,
        location
    }: SiteFooterProps
) {
    const year = new Date().getFullYear();
    // calculate map url in server component
    const mapUrl = resolveMapUrl(location, contact);
    const embedUrl = hasCoordinates(location)
        ? buildOsmEmbedUrl(location.latitude, location.longitude)
        : null;
    const locationLabel = formatLocationLabel(contact, locale);

    return <footer className="border-t border-border bg-muted/30 text-foreground">
        <div className="mx-auto w-full max-w-352 px-4 sm:px-6 lg:px-8">
            {/* Mobile 1 column, table 2 columns, desktop 3 columns */}
            <div className="grid grid-cols-1 gap-x-8 gap-y-8 py-12 md:grid-cols-2 lg:flex lg:py-14">
                <FooterBrand
                    schoolName={schoolName}
                    logo={logo}
                    tagline={tagline}
                    socialLinks={socialLinks}
                    className="min-w-0 order-1 md:order-1 lg:order-1 lg:flex-4"
                />

                <FooterNav className="min-w-0 order-4 md:order-2 lg:order-2 lg:flex-2"/>

                <FooterContact
                    contact={contact}
                    officeHours={officeHours}
                    locale={locale}
                    className="min-w-0 order-2 md:order-3 lg:order-3 lg:flex-3"
                />

                {(mapUrl || embedUrl) && (
                    <FooterMap
                        schoolName={schoolName}
                        mapUrl={mapUrl}
                        embedUrl={embedUrl}
                        locationLabel={locationLabel}
                        className="min-w-0 order-3 md:order-4 lg:order-4 lg:flex-3"
                    />
                )}
            </div>

            <Separator/>

            <FooterBottomBar
                year={year}
                schoolName={schoolName}
                footerText={footerText}
            />
        </div>
    </footer>
}
