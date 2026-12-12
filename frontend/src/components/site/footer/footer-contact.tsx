import type {SiteContactInfo} from "@/features/site/site-types";
import type {SupportedLanguage} from "@/i18n/routing";
import {formatAddressLines, formatTelHref} from "@/lib/format/address";
import {getTranslations} from "next-intl/server";
import {cn} from "cn";
import {Clock, Mail, MapPin, Phone} from "lucide-react";

export type FooterContactContent = {
    addressLines: string[];
    phone: string | null;
    telHref: string | null;
    email: string | null;
    hoursLines: string[];
    hasContent: boolean;
}

function getFooterContactContent(
    contact: SiteContactInfo,
    officeHours: string | null,
    locale: SupportedLanguage,
): FooterContactContent {
    const addressLines = formatAddressLines(contact, locale);
    const phone = contact.phone.trim() || null;
    const telHref = phone ? formatTelHref(phone) : null;
    const email = contact.email.trim() || null;
    // 数据库 office_hours 支持换行符分隔多条时间段，按行拆开并过滤空行
    const hoursLines = (officeHours ?? "")
        .split(/\r?\n/)
        .map((line) => line.trim())
        .filter(Boolean);

    const hasContent =
        addressLines.length > 0 ||
        Boolean(phone) ||
        Boolean(email) ||
        hoursLines.length > 0;

    return {
        addressLines,
        phone,
        telHref,
        email,
        hoursLines,
        hasContent,
    };
}

type FooterContactProps = {
    contact: SiteContactInfo;
    officeHours: string | null;
    locale: SupportedLanguage;
    className?: string;
}

export async function FooterContact({contact, officeHours, locale, className}: FooterContactProps) {
    const content = getFooterContactContent(contact, officeHours, locale);
    if (!content.hasContent) {
        return null;
    }

    const tContact = await getTranslations("site.footer.contact");

    const hasAddressDetails = content.addressLines.length > 0 || Boolean(content.phone) || Boolean(content.email);

    return <section
        aria-labelledby="footer-contact-heading"
        className={cn("flex flex-col gap-3", className)}
    >
        <h2
            id="footer-contact-heading"
            className="text-xs font-semibold tracking-wider text-foreground uppercase text-start"
        >
            {tContact("title")}
        </h2>

        {
            hasAddressDetails && <address className="not-italic">
                <ul className="flex flex-col gap-2.5 text-sm text-muted-foreground">
                    {/* Address Lines */
                        content.addressLines.length > 0 && <li className="flex items-start gap-2.5">
                            <MapPin aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-muted-foreground"/>
                            <p className="flex flex-col leading-relaxed text-start">
                                {content.addressLines.map((line, index) => (
                                    <span key={`${line}-${index}`}>{line}</span>
                                ))}
                            </p>
                        </li>
                    }

                    {/* Phone contact */
                        content.phone && <li className="flex items-start gap-2.5">
                            <Phone aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-muted-foreground"/>
                            {content.telHref
                                ? <a
                                    href={content.telHref}
                                    dir="ltr"
                                    className="rounded-sm transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
                                >
                                    {content.phone}
                                </a>
                                : <span dir="ltr">{content.phone}</span>
                            }
                        </li>
                    }

                    {/* Email address */
                        content.email && <li className="flex items-start gap-2.5">
                            <Mail aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-muted-foreground"/>
                            <a
                                href={`mailto:${content.email}`}
                                dir="ltr"
                                className="min-w-0 break-all rounded-sm transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
                            >
                                {content.email}
                            </a>
                        </li>
                    }
                </ul>
            </address>
        }

        {/* Office Hours */
            content.hoursLines.length > 0 && <dl className="flex items-start gap-2.5 text-sm text-muted-foreground">
                <dt className="mt-0.5 shrink-0">
                    <Clock aria-hidden="true" className="size-4 text-muted-foreground"/>
                    <span className="sr-only">{tContact("hoursLabel")}</span>
                </dt>
                <dd className="flex flex-col leading-relaxed text-start">
                    {content.hoursLines.map((line, index) => {
                        return <span key={`${line}-${index}`}>{line}</span>;
                    })}
                </dd>
            </dl>
        }
    </section>
}
