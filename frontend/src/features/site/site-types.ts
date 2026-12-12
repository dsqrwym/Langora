/**
 * media_assets + media_asset_translations
 */
export type SiteMediaImage = {
    url: string;
    alt: string | null;
    width: number | null;
    height: number | null;
}

export type SiteContactInfo = {
    email: string;
    phone: string;
    addressLine1: string;
    addressLine2: string | null;
    city: string;
    stateProvince: string | null;
    postalCode: string | null;
    countryCode: string;
    timezone: string;
}

export type SiteLocation = {
    latitude: number | null;
    longitude: number | null;
    mapUrl: string | null;
}

export type SiteSocialLink = {
    platform: string;
    url: string | null;
    handle: string | null;
    label: string | null;
    qrImage: SiteMediaImage | null;
}

export type SiteShellData = {
    schoolName: string;
    showHeaderSchoolName: boolean;
    logo: SiteMediaImage | null;
    tagline: string | null;
    footerText: string | null;
    officeHours: string | null;
    contact: SiteContactInfo;
    location: SiteLocation;
    socialLinks: SiteSocialLink[];
}