import type {SiteShellData} from "@/features/site/site-types";
import type {SiteEndpoint} from "@/features/site/api/site-endpoint";
import type {SupportedLanguage} from "@/i18n/routing";
import {safeApiCall} from "@/lib/api/safe-api-call";
import {InvalidResponseError} from "@/lib/api/api-types";

const FALLBACK_SITE_SHELL: SiteShellData = {
    schoolName: "Langora School",
    showHeaderSchoolName: true,
    logo: null,
    tagline: null,
    footerText: null,
    officeHours: null,
    contact: {
        email: "",
        phone: "",
        addressLine1: "",
        addressLine2: null,
        city: "",
        stateProvince: null,
        postalCode: null,
        countryCode: "",
        timezone: "UTC",
    },
    location: {
        latitude: null,
        longitude: null,
        mapUrl: null,
    },
    socialLinks: [],
}

export function createSiteRepository(endpoint: SiteEndpoint) {
    return {
        getSiteShell(lang: SupportedLanguage) {
            return safeApiCall(async () => {
                const data = await endpoint.getSiteShell(lang);
                if (!data) {
                    throw new InvalidResponseError("Site shell response has no data");
                }
                return data;
            });
        },
        async getSiteShellOrFallback(lang: SupportedLanguage): Promise<SiteShellData> {
            const result = await this.getSiteShell(lang);
            if (result.success) {
                return result.data;
            }
            console.error("[siteRepository.getSiteShellOrFallback]", result.error);
            return FALLBACK_SITE_SHELL;
        },
    }
}
