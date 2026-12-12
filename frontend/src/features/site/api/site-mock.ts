import type {
    SiteContactInfo,
    SiteLocation,
    SiteMediaImage,
    SiteShellData,
    SiteSocialLink,
} from "@/features/site/site-types";
import type {SupportedLanguage} from "@/i18n/routing";

type MockSiteScenario =
    | "normal"
    | "mediumName"
    | "longName"
    | "logoOnly"
    | "noLogo"
    | "brokenLogo"
    | "minimal"
    | "richFooter"
    | "customMapNoCoords"
    | "addressOnlyMap"
    | "brokenQr";

const ACTIVE_MOCK_SCENARIO: MockSiteScenario = "richFooter";

const PLACEHOLDER_CONTACT: SiteContactInfo = {
    email: "hello@demo-school.example.org",
    phone: "+34 000 000 000",
    addressLine1: "Calle de la Brisa 18",
    addressLine2: "Edificio Norte, Planta 2",
    city: "Madrid",
    stateProvince: "Madrid",
    postalCode: "28000",
    countryCode: "ES",
    timezone: "Europe/Madrid",
};

const PLACEHOLDER_LOCATION: SiteLocation = {
    latitude: 40.416775,
    longitude: -3.70379,
    mapUrl: null,
};

const PLACEHOLDER_LOGO: SiteMediaImage = {
    url: "/langora.svg",
    alt: null,
    width: 628,
    height: 602,
};

const PLACEHOLDER_WIDE_LOGO: SiteMediaImage = {
    url: "/langora.svg",
    alt: null,
    width: 628,
    height: 602,
};

const OTHER_LINK_LABELS: Record<SupportedLanguage, string> = {
    zh: "家长校历",
    en: "School Calendar",
    es: "Calendario escolar",
};

const SECOND_WECHAT_LABELS: Record<SupportedLanguage, string> = {
    zh: "教务微信（分部）",
    en: "Admissions WeChat",
    es: "WeChat de admisiones",
};

const buildSocialLinks = (locale: SupportedLanguage): SiteSocialLink[] => [
    {
        platform: "WECHAT",
        url: null,
        handle: "langora_demo_id",
        label: null,
        qrImage: null,
    },
    {
        platform: "WHATSAPP",
        url: "https://wa.me/34000000000",
        handle: "+34 000 000 000",
        label: null,
        qrImage: null,
    },
    {
        platform: "INSTAGRAM",
        url: "https://www.instagram.com/langora.demo.school",
        handle: "@langora.demo.school",
        label: null,
        qrImage: null,
    },
    {
        platform: "YOUTUBE",
        url: "https://www.youtube.com/@langora-demo",
        handle: "@langora-demo",
        label: null,
        qrImage: null,
    },
    {
        platform: "XIAOHONGSHU",
        url: "https://www.xiaohongshu.com/user/profile/000000000000000000000000",
        handle: null,
        label: null,
        qrImage: null,
    },
    {
        platform: "OTHER",
        url: "https://example.org/parents-calendar",
        handle: null,
        label: OTHER_LINK_LABELS[locale],
        qrImage: null,
    },
];

const buildRichSocialLinks = (locale: SupportedLanguage): SiteSocialLink[] => [
    {
        platform: "WECHAT",
        url: null,
        handle: "langora_demo_main",
        label: null,
        qrImage: {
            url: "/langora.svg",
            alt: null,
            width: 628,
            height: 602,
        },
    },
    {
        platform: "WECHAT",
        url: null,
        handle: "langora_demo_admissions",
        label: SECOND_WECHAT_LABELS[locale],
        qrImage: null,
    },
    {
        platform: "LINE",
        url: "https://line.me/R/ti/p/@langora_demo",
        handle: "@langora_demo",
        label: null,
        qrImage: null,
    },
    {
        platform: "KAKAOTALK",
        url: null,
        handle: "langora_kakao_demo",
        label: null,
        qrImage: null,
    },
    {
        platform: "WHATSAPP",
        url: "https://wa.me/34000000000",
        handle: "+34 000 000 000",
        label: null,
        qrImage: null,
    },
    {
        platform: "TELEGRAM",
        url: "https://t.me/langora_demo",
        handle: "@langora_demo",
        label: null,
        qrImage: null,
    },
    {
        platform: "FACEBOOK",
        url: "https://www.facebook.com/langora.demo",
        handle: null,
        label: null,
        qrImage: null,
    },
    {
        platform: "DOUYIN",
        url: "https://www.douyin.com/user/demo",
        handle: null,
        label: null,
        qrImage: null,
    },
    {
        platform: "VK",
        url: "https://vk.com/langora_demo",
        handle: null,
        label: null,
        qrImage: null,
    },
    {
        platform: "WEBSITE",
        url: "https://demo-school.example.org",
        handle: null,
        label: null,
        qrImage: null,
    },
    {
        // 故意写入未知平台名，验证前端降级为 OTHER 图标且不崩页
        platform: "THREADS",
        url: "https://example.org/community",
        handle: null,
        label: null,
        qrImage: null,
    },
];

const BASE_MOCK_BY_LOCALE: Record<SupportedLanguage, SiteShellData> = {
    zh: {
        schoolName: "朗语社周末中文学校",
        showHeaderSchoolName: true,
        logo: PLACEHOLDER_LOGO,
        tagline: "让孩子在异乡，也听得懂故乡的故事。",
        footerText: "演示站点 · 学校名称、地址与联系方式均为虚构数据",
        officeHours: "周六 10:00 – 14:00（学期内）\n周三 17:00 – 19:00（咨询接待）",
        contact: PLACEHOLDER_CONTACT,
        location: PLACEHOLDER_LOCATION,
        socialLinks: buildSocialLinks("zh"),
    },
    en: {
        schoolName: "Langora Weekend Chinese School",
        showHeaderSchoolName: true,
        logo: PLACEHOLDER_LOGO,
        tagline: "Where heritage language stays alive, one weekend at a time.",
        footerText: "Demo site · All school details, contacts, and links are fictional",
        officeHours: "Saturdays 10:00 – 14:00 (term time)\nWednesdays 17:00 – 19:00 (office hours)",
        contact: PLACEHOLDER_CONTACT,
        location: PLACEHOLDER_LOCATION,
        socialLinks: buildSocialLinks("en"),
    },
    es: {
        schoolName: "Escuela de Chino Langora",
        showHeaderSchoolName: true,
        logo: PLACEHOLDER_LOGO,
        tagline: "Un lugar donde la lengua materna se vive cada semana.",
        footerText: "Sitio de demostración · Todos los datos de la escuela son ficticios",
        officeHours: "Sábados 10:00 – 14:00 (periodo lectivo)\nMiércoles 17:00 – 19:00 (secretaría)",
        contact: PLACEHOLDER_CONTACT,
        location: PLACEHOLDER_LOCATION,
        socialLinks: buildSocialLinks("es"),
    },
};

const MEDIUM_NAME_BY_LOCALE: Record<SupportedLanguage, string> = {
    zh: "示例多语言示范实验学校",
    en: "Demo Heritage Language Academy",
    es: "Escuela Demo de Idiomas y Cultura",
};

const LONG_NAME_BY_LOCALE: Record<SupportedLanguage, string> = {
    zh: "示例地区国际多语言示范教育与传统文化综合实验学校（超长校名溢出与提示框测试）",
    en: "Demo International Heritage Language, Cultural Studies and Weekend Community Academy School",
    es: "Escuela Internacional de Demostración de Lengua Materna, Cultura y Educación Comunitaria",
};

export function getMockSiteShell(locale: SupportedLanguage): SiteShellData {
    const base = BASE_MOCK_BY_LOCALE[locale];
    switch (ACTIVE_MOCK_SCENARIO) {
        case "mediumName":
            return {...base, schoolName: MEDIUM_NAME_BY_LOCALE[locale]};
        case "longName":
            return {...base, schoolName: LONG_NAME_BY_LOCALE[locale]};
        case "logoOnly":
            return {
                ...base,
                showHeaderSchoolName: false,
                logo: PLACEHOLDER_WIDE_LOGO,
            };
        case "noLogo":
            return {...base, logo: null};
        case "brokenLogo":
            return {
                ...base,
                showHeaderSchoolName: false,
                logo: {
                    url: "/mock/does-not-exist.webp",
                    alt: base.schoolName,
                    width: 240,
                    height: 60,
                },
            };
        case "minimal":
            return {
                ...base,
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
            };
        case "richFooter":
            return {
                ...base,
                socialLinks: buildRichSocialLinks(locale),
            };
        case "customMapNoCoords":
            return {
                ...base,
                location: {
                    latitude: null,
                    longitude: null,
                    mapUrl: "https://www.openstreetmap.org/?mlat=40.416775&mlon=-3.703790#map=16/40.416775/-3.703790",
                },
            };
        case "addressOnlyMap":
            return {
                ...base,
                location: {
                    latitude: null,
                    longitude: null,
                    mapUrl: null,
                },
            };
        case "brokenQr":
            return {
                ...base,
                socialLinks: [
                    {
                        platform: "WECHAT",
                        url: null,
                        handle: "langora_demo_id",
                        label: null,
                        qrImage: {
                            url: "/mock/qr-does-not-exist.webp",
                            alt: null,
                            width: 160,
                            height: 160,
                        },
                    },
                    ...base.socialLinks.slice(1),
                ],
            };
        case "normal":
        default:
            return base;
    }
}