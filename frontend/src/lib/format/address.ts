export type AddressField = {
    addressLine1: string;
    addressLine2: string | null;
    city: string;
    stateProvince: string | null;
    postalCode: string | null;
    countryCode: string;
}

export type MapLocationFields = {
    latitude: number | null;
    longitude: number | null;
    mapUrl: string | null;
}

// Regular expression to match a two-letter country code
const COUNTRY_CODE_PATTERN = /^[A-Z]{2}$/;
const IGNORED_COUNTRY_CODES = new Set(["XX", "ZZ"]);
// Delta for latitude in map embed 0.003° ≈ 333 m， 666 m street view
const MAP_EMBED_LAT_DELTA = 0.003;

/**
 * Check is valid coordinates
 * @param location
 */
export function hasCoordinates<T extends Pick<MapLocationFields, "latitude" | "longitude">>(
    location: T,
): location is T & { latitude: number; longitude: number } {
    return (
        typeof location.latitude === "number" &&
        Number.isFinite(location.latitude) &&
        location.latitude >= -90 &&
        location.latitude <= 90 &&
        typeof location.longitude === "number" &&
        Number.isFinite(location.longitude) &&
        location.longitude >= -180 &&
        location.longitude <= 180
    );
}

export function formatCountryName(countryCode: string, locale: string): string | null {
    const code = countryCode.trim().toUpperCase();
    if (!COUNTRY_CODE_PATTERN.test(code) || IGNORED_COUNTRY_CODES.has(code)) {
        return null;
    }

    try {
        const displayNames = new Intl.DisplayNames([locale], {type: "region"});
        return displayNames.of(code) ?? code;
    } catch {
        return code;
    }
}

function getDistinctStateProvince(city: string, stateProvince: string | null): string {
    const cleanState = stateProvince?.trim() ?? "";
    if (!cleanState) return "";
    if (cleanState.toLowerCase() === city.toLowerCase()) return "";
    return cleanState;
}

/**
 * Format address lines for display for example
 * [
 *  Line 1,
 *  Line 2,
 *  code State, Country
 * ]
 * @param contact
 * @param locale
 */
export function formatAddressLines(contact: AddressField, locale: string): string[] {
    const line1 = contact.addressLine1.trim();
    const line2 = contact.addressLine2?.trim() ?? "";
    const city = contact.city.trim();
    const postalCode = contact.postalCode?.trim() ?? "";
    const distinctState = getDistinctStateProvince(city, contact.stateProvince);

    if (!line1 && !line2 && !city && !postalCode && !distinctState) {
        return [];
    }

    const lines: string[] = [];
    if (line1) lines.push(line1);
    if (line2) lines.push(line2);

    const countryName = formatCountryName(contact.countryCode, locale);
    const cityPart = [postalCode, city].filter(Boolean).join(" ");

    const localitySegments = [cityPart, distinctState, countryName].filter(Boolean);

    if (localitySegments.length > 0) {
        lines.push(localitySegments.join(", "));
    }

    return lines;
}

/**
 * Format a location label for a given address for example "City, Country"
 * @param contact
 * @param locale
 */
export function formatLocationLabel(contact: AddressField, locale: string): string | null {
    const city = contact.city.trim();
    const countryName = formatCountryName(contact.countryCode, locale);
    const label = [city, countryName].filter(Boolean).join(", ");
    if (label) {
        return label;
    }
    return contact.addressLine1.trim() || null;
}

/**
 * Build Address Search for OpenStreetMap Nominatim
 * https://wiki.openstreetmap.org/wiki/Browsing#Other_URL_tricks
 * @param contact
 */
export function buildAddressSearchQuery(contact: AddressField): string | null {
    const line1 = contact.addressLine1.trim();
    const city = contact.city.trim();
    if (!line1 && !city) {
        return null;
    }

    const postalCode = contact.postalCode?.trim() ?? "";
    const distinctState = getDistinctStateProvince(city, contact.stateProvince);
    const code = contact.countryCode.trim().toUpperCase();

    const validCountryCode = COUNTRY_CODE_PATTERN.test(code) && !IGNORED_COUNTRY_CODES.has(code) ? code : "";

    const parts = [line1, postalCode, city, distinctState, validCountryCode].filter(Boolean);
    return parts.length > 0 ? parts.join(", ") : null;
}

export function resolveMapUrl(location: MapLocationFields, contact: AddressField): string | null {
    const rawMapUrl = location.mapUrl?.trim();
    if (rawMapUrl) {
        try {
            const parsed = new URL(rawMapUrl);
            if (parsed.protocol === "https:") {
                return rawMapUrl;
            }
        } catch {}
    }

    if (hasCoordinates(location)) {
        const lat = location.latitude.toFixed(6);
        const lon = location.longitude.toFixed(6);
        // mlat/mlon 用于在地图上插标记针，#map=16/lat/lon 控制初始缩放级别为 16（街道级）
        return `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=16/${lat}/${lon}`;
    }

    const query = buildAddressSearchQuery(contact);
    if (query) {
        return `https://www.openstreetmap.org/search?query=${encodeURIComponent(query)}`;
    }

    return null;
}

function clamp(value: number, min: number, max: number): number {
    return Math.min(max, Math.max(min, value));
}

/**
 * According WGS-84 generate OpenStreetMap iframe url
 * https://wiki.openstreetmap.org/wiki/Export#Embeddable_HTML
 * @param latitude
 * @param longitude
 */
export function buildOsmEmbedUrl(latitude: number, longitude: number):string{
    // 纬度 1° 恒约 111km，但经度 1° 的实际距离会随纬度升高按 cos(lat) 变窄
    // 除以 cos(lat) 补偿横向压缩，让赤道、马德里、北欧展示的地图实际物理视野比例一致
    // Math.max(..., 0.2) 防止极地附近 cos(90°) 趋近 0 导致除零爆炸
    const cosLat = Math.max(Math.cos((latitude * Math.PI) / 180), 0.2);
    const lonDelta = MAP_EMBED_LAT_DELTA / cosLat;

    // 夹取到合法经纬度极值，防止靠近 ±180° 日界线或两极时拼出越界 bbox
    const minLon = clamp(longitude - lonDelta, -180, 180).toFixed(6);
    const minLat = clamp(latitude - MAP_EMBED_LAT_DELTA, -90, 90).toFixed(6);
    const maxLon = clamp(longitude + lonDelta, -180, 180).toFixed(6);
    const maxLat = clamp(latitude + MAP_EMBED_LAT_DELTA, -90, 90).toFixed(6);

    const params = new URLSearchParams({
        bbox: `${minLon},${minLat},${maxLon},${maxLat}`,
        layer: "mapnik",
        marker: `${latitude.toFixed(6)},${longitude.toFixed(6)}`,
    });

    return `https://www.openstreetmap.org/export/embed.html?${params.toString()}`;
}

/**
 * Format "+34 000 000 000" to  standard tel: href like "tel:+34000000000"
 * https://datatracker.ietf.org/doc/html/rfc3966
 * @param phone
 */
export function formatTelHref(phone: string): string | null {
    const trimmed = phone.trim();
    const digits = trimmed.replace(/\D/g, "");
    if (!digits) {
        return null;
    }
    return trimmed.startsWith("+") ? `tel:+${digits}` : `tel:${digits}`;
}