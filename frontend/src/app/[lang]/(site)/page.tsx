import {LANGUAGE_LABELS, SUPPORTED_LANGUAGES, type SupportedLanguage} from "@/i18n/routing";
import {Link} from "@/i18n/navigation";
import {getCachedSiteShell} from "@/features/site/api/site-server";

export default async function HomePage({params}: PageProps<'/[lang]'>) {
    const {lang} = await params as { lang: SupportedLanguage };
    const {schoolName, tagline} = await getCachedSiteShell(lang);

    return (
        <div className="mx-auto flex w-full max-w-3xl flex-col justify-center gap-10 px-6 py-16">
            <header className="space-y-3">
                <p className="font-mono text-[10px] tracking-[0.3em] text-muted-foreground uppercase">
                    Langora
                </p>
                <h1 className="text-4xl font-semibold tracking-tight text-balance sm:text-5xl">
                    {schoolName}
                </h1>
                {tagline && (
                    <p className="max-w-xl text-sm leading-relaxed text-muted-foreground">
                        {tagline}
                    </p>
                )}
            </header>

            <section className="space-y-3">
                <h2 className="font-mono text-[10px] tracking-[0.2em] text-muted-foreground uppercase">
                    Language
                </h2>
                <div className="flex flex-wrap gap-2">
                    {SUPPORTED_LANGUAGES.map((language) => (
                        <Link
                            key={language}
                            href="/"
                            locale={language}
                            aria-current={language === lang ? "page" : undefined}
                            className="rounded-full border border-border px-3.5 py-1.5 text-xs font-medium transition-colors hover:bg-muted aria-[current=page]:bg-primary aria-[current=page]:text-primary-foreground"
                        >
                            {LANGUAGE_LABELS[language]}
                        </Link>
                    ))}
                </div>
            </section>

            <section className="space-y-3">
                <h2 className="font-mono text-[10px] tracking-[0.2em] text-muted-foreground uppercase">
                    Pages
                </h2>
                <nav className="flex flex-wrap items-center gap-3 text-xs">
                    <Link
                        href="/admin"
                        className="rounded-md border border-border px-3 py-1.5 font-medium transition-colors hover:bg-muted"
                    >
                        Admin
                    </Link>
                    <Link
                        href="/missing-page"
                        className="rounded-md border border-border px-3 py-1.5 font-medium transition-colors hover:bg-muted"
                    >
                        404 demo
                    </Link>
                </nav>
            </section>
        </div>
    );
}
