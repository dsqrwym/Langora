import {cn} from "cn";
import {getTranslations} from "next-intl/server";
import {SITE_NAV_KEYS} from "@/features/site/site-navigations";
import {Link} from "@/i18n/navigation";

type FooterNavProps = {
    className?: string;
}

export async function FooterNav({className}: FooterNavProps) {
    const [tFooterNav, tNav] = await Promise.all([
        getTranslations("site.footer.nav"),
        getTranslations("site.nav"),
    ]);

    return <nav
        aria-labelledby="footer-nav-heading"
        className={cn("flex flex-col gap-3", className)}
    >
        <h2
            id="footer-nav-heading"
            className="text-xs font-semibold tracking-wider text-foreground uppercase text-start"
        >
            {tFooterNav("title")}
        </h2>

        <ul className="grid grid-cols-2 gap-x-4 gap-y-2 md:grid-cols-1">
            {SITE_NAV_KEYS.map((item) => (
                <li key={item.key}>
                    <Link
                        href={item.path}
                        className="inline-flex w-fit items-center rounded-sm py-0.5 text-sm text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
                    >
                        {tNav(item.key)}
                    </Link>
                </li>
            ))}
        </ul>
    </nav>
}
