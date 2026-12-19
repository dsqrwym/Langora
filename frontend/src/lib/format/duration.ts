export type DurationParts = {
    hours: number;
    minutes: number;
    seconds: number;
}

export type DurationStyle = "long" | "short" | "narrow"

const SECONDS_PER_MINUTE = 60;
const SECONDS_PER_HOUR = 60 * SECONDS_PER_MINUTE;
const CLOCK_PAD_LENGTH = 2;

type DurationFormatLike = {
    format: (duration: Partial<DurationParts>) => string;
}

type DurationFormatConstructor = new (
    locales: string | string[],
    options?: { style?: DurationStyle },
) => DurationFormatLike

export function splitDurationSeconds(totalSeconds: number): DurationParts {
    const safeSeconds = Number.isFinite(totalSeconds) && totalSeconds > 0
        ? Math.ceil(totalSeconds)
        : 0;

    const hours = Math.floor(safeSeconds / SECONDS_PER_HOUR);
    const minutes = Math.floor((safeSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE);
    const seconds = safeSeconds % SECONDS_PER_MINUTE;

    return {hours, minutes, seconds};
}

export function formatDuration(totalSeconds: number, locale: string, style: DurationStyle = "long") {
    const {hours, minutes, seconds} = splitDurationSeconds(totalSeconds);

    const nonZero: Partial<DurationParts> = {};
    if (hours > 0) nonZero.hours = hours;
    if (minutes > 0) nonZero.minutes = minutes;
    if (seconds > 0 || (hours === 0 && minutes === 0)) nonZero.seconds = seconds;

    // Intl.DurationFormatChrome 129+ / Safari 16.4+ / Firefox 136+ / Node 22+
    const DurationFormatCtor = (Intl as unknown as { DurationFormat?: DurationFormatConstructor }).DurationFormat;

    if (typeof DurationFormatCtor === "function") {
        try {
            return new DurationFormatCtor(locale, {style}).format(nonZero);
        } catch {
            // 异常 locale 回退到下方标准方案
        }
    }

    try {
        const parts: string[] = [];
        const unitEntries: Array<["hour" | "minute" | "second", number | undefined]> = [
            ["hour", nonZero.hours],
            ["minute", nonZero.minutes],
            ["second", nonZero.seconds],
        ];

        for (const [unit, value] of unitEntries) {
            if (value === undefined) continue;
            parts.push(
                new Intl.NumberFormat(locale, {
                    style: "unit",
                    unit,
                    unitDisplay: style,
                }).format(value),
            );
        }

        const listType = style === "long" ? "conjunction" : "unit";
        return new Intl.ListFormat(locale, {style, type: listType}).format(parts);
    } catch {
        return [
            nonZero.hours !== undefined ? `${nonZero.hours}h` : "",
            nonZero.minutes !== undefined ? `${nonZero.minutes}m` : "",
            nonZero.seconds !== undefined ? `${nonZero.seconds}s` : "",
        ].filter(Boolean).join(" ");
    }
}

export function formatCountdownClock(totalSeconds: number): string {
    const {hours, minutes, seconds} = splitDurationSeconds(totalSeconds);
    const pad = (n: number) => String(n).padStart(CLOCK_PAD_LENGTH, "0");

    if (hours > 0) {
        return `${pad(hours)}:${pad(minutes)}:${pad(seconds)}`;
    }
    return `${pad(minutes)}:${pad(seconds)}`;
}