type FooterBottomBarProps = {
    year: number;
    schoolName: string;
    footerText: string | null;
}

export function FooterBottomBar({year, schoolName, footerText}: FooterBottomBarProps) {
    footerText = footerText?.trim() || null;
    return <div className="py-5">
        <small
            className="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs leading-relaxed text-muted-foreground text-start">
            <span>
                {`© ${year} ${schoolName}`}
            </span>
            {footerText && <>
                {/* Dot is for spacing and will be hidden from screen readers */}
                <span aria-hidden="true" className="text-border max-sm:hidden">•</span>
                <span>{footerText}</span>
            </>}
        </small>
    </div>
}