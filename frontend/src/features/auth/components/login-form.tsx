"use client";

import {cn} from "cn"

import {Button} from "@/components/ui/button"
import {Field, FieldError, FieldGroup, FieldLabel,} from "@/components/ui/field"
import {Input} from "@/components/ui/input"
import * as React from "react";
import {useEffect, useRef, useState} from "react";
import {Spinner} from "@/components/ui/spinner";
import {createLoginSchema, type LoginFormValues} from "@/features/auth/auth-schemas";
import {useForm, useWatch} from "react-hook-form";
import {zodResolver} from "@hookform/resolvers/zod";
import {authRepository} from "@/features/auth/api/auth-client";
import {showWarningToast} from "@/lib/toast-manager";
import {removeTurnstile, renderTurnstile, resetTurnstile} from "@/features/auth/captcha/turnstile";
import {loginAdmin} from "@/features/auth/session/auth-session";
import {ApiError, getRateLimitRetryAfterSeconds} from "@/lib/api/api-types";
import {ErrorCode} from "@/lib/api/api-error-codes";
import {ADMIN_USERNAME_MAX_LENGTH, EMAIL_MAX_LENGTH} from "@/lib/validation/field-limits";
import {withFormat} from "@/lib/form/with-format";
import {reportError} from "@/lib/reportError";
import {useLocale, useTranslations} from "next-intl";
import {formatCountdownClock} from "@/lib/format/duration";
import {useResolvedTheme} from "@/lib/theme";

type CaptchaStatus = "idle" | "loading" | "ready" | "error"

const SECOND_MS = 1_000;

export function LoginForm(
    {
        className,
        ...props
    }: React.ComponentProps<"form">
) {
    const locale = useLocale();
    const resolvedTheme = useResolvedTheme();
    const tAuth = useTranslations("auth");
    const tAuthErrors = useTranslations("auth.errors");
    const tCommonErrors = useTranslations("common.errors");
    const schema = createLoginSchema(tAuthErrors);

    const {
        control, register, handleSubmit, setError, setFocus,
        formState: {errors, isSubmitting, isValid}
    } = useForm<LoginFormValues>({
        resolver: zodResolver(schema),
        defaultValues: {identifier: "", password: ""},
        mode: "onChange"
    });

    // 后端要求人机验证时才为 true 绝大多数用户永远不加载 Cloudflare 脚本
    const [captchaRequired, setCaptchaRequired] = useState(false);
    const [captchaStatus, setCaptchaStatus] = useState<CaptchaStatus>("idle");
    const [captchaToken, setCaptchaToken] = useState<string | undefined>(undefined);
    const [captchaReloadKey, setCaptchaReloadKey] = useState(0);

    // 429 Retry-After
    const [cooldownSeconds, setCooldownSeconds] = useState(0);
    const isCoolingDown = cooldownSeconds > 0;

    const captchaSlot = useRef<HTMLDivElement | null>(null);
    const captchaWidget = useRef<string | null>(null);

    const isEmail = useWatch({control, name: "identifier"})?.includes("@");
    // React 把 disabled 写进 DOM 之前连点两下会双触发 而 ref 读写立即生效
    const submittingRef = useRef(false);

    const identifier = withFormat(register("identifier"), (raw) => {
        const formatted = raw.trim();
        if (formatted.includes("@")) {
            return formatted.toLowerCase().slice(0, EMAIL_MAX_LENGTH);
        }

        return formatted.slice(0, ADMIN_USERNAME_MAX_LENGTH);
    });
    const identifierError = identifier.name + "-error";

    const password = register("password");
    const passwordError = password.name + "-error";

    // 429 cooldown
    useEffect(() => {
        if (!isCoolingDown) return;

        const timer = window.setInterval(() => {
            setCooldownSeconds((prev) => (prev <= 1 ? 0 : prev - 1));
        }, SECOND_MS);

        return () => window.clearInterval(timer);
    }, [isCoolingDown]);

    useEffect(() => {
        if (!captchaRequired || !captchaSlot.current) return;

        let cancelled = false;
        setCaptchaStatus("loading");
        setCaptchaToken(undefined);

        void (async () => {
            try {
                const config = await authRepository.captchaConfig();
                if (cancelled || !captchaSlot.current) return;

                if (!config.success) {
                    console.error("[login] captcha config failed", config.error);
                    setCaptchaStatus("error");
                    reportError(config.error, tCommonErrors, locale);
                    return;
                }

                if (!config.data.siteKey) {
                    console.error("[login] captcha config missing siteKey", config.data);
                    setCaptchaStatus("error");
                    showWarningToast({title: tAuth("captchaLoadFailed")});
                    return;
                }

                const widgetId = await renderTurnstile(captchaSlot.current, {
                    siteKey: config.data.siteKey,
                    action: config.data.action,
                    language: locale === "zh" ? "zh-cn" : locale,
                    theme: resolvedTheme,
                    onSuccess: (token) => {
                        if (!cancelled) setCaptchaToken(token);
                    },
                    onExpired: () => {
                        if (!cancelled) {
                            setCaptchaToken(undefined);
                            if (captchaWidget.current) resetTurnstile(captchaWidget.current);
                        }
                    },
                    onError: () => {
                        if (!cancelled) {
                            setCaptchaToken(undefined);
                            setCaptchaStatus("error");
                        }
                    },
                });

                if (cancelled) {
                    // 异步渲染完成时组件已卸载或已触发新一轮加载，立即清理避免残留
                    removeTurnstile(widgetId);
                    return;
                }

                captchaWidget.current = widgetId;
                setCaptchaStatus("ready");
            } catch (err) {
                if (cancelled) return;
                console.error("[login] turnstile render failed", err);
                setCaptchaStatus("error");
                showWarningToast({title: tAuth("captchaLoadFailed")});
            }
        })();

        return () => {
            cancelled = true;
            if (captchaWidget.current) {
                removeTurnstile(captchaWidget.current);
                captchaWidget.current = null;
            }
        };
    }, [captchaRequired, captchaReloadKey, tAuth, tCommonErrors, locale, resolvedTheme]);

    const resetActiveCaptcha = () => {
        setCaptchaToken(undefined);
        if (captchaWidget.current) {
            resetTurnstile(captchaWidget.current);
        }
    };

    const handleRetryCaptcha = () => {
        setCaptchaReloadKey((key) => key + 1);
    };


    // eslint-disable-next-line react-hooks/refs
    const onSubmit = handleSubmit(async ({identifier, password}) => {
        if (submittingRef.current || isCoolingDown) return;
        // 比如页面重新加载
        if (captchaRequired && !captchaToken) {
            showWarningToast({title: tAuth("captchaRequired")});
            return;
        }

        submittingRef.current = true;
        try {
            const result = await loginAdmin(identifier, password, captchaToken);
            if (result.success) return;

            const {error} = result;

            if (error instanceof ApiError) {
                switch (error.code) {
                    case ErrorCode.AUTH_CAPTCHA_REQUIRED:
                        if (!captchaRequired) {
                            setCaptchaRequired(true);
                        } else if (!captchaWidget.current) {
                            // 仅在 widget 此前加载失败未渲染出来时才触发重建
                            setCaptchaReloadKey((key) => key + 1);
                        }
                        showWarningToast({title: tAuth("captchaRequired")});
                        return;

                    case ErrorCode.AUTH_CAPTCHA_INVALID:
                        // token 已被后端消费：重置 widget 让用户重新验证
                        resetActiveCaptcha();
                        showWarningToast({title: tAuth("captchaFailed")});
                        return;

                    case ErrorCode.AUTH_CAPTCHA_UNAVAILABLE:
                        resetActiveCaptcha();
                        showWarningToast({title: tAuth("captchaUnavailable")});
                        return;

                    case ErrorCode.AUTH_INVALID_CREDENTIALS:
                        // Turnstile token 是一次性的，后端校验密码前已向 Cloudflare 核销，必须重置
                        if (captchaToken) {
                            resetActiveCaptcha();
                        }
                        const message = isEmail
                            ? tAuthErrors("invalidEmailCredentials")
                            : tAuthErrors("invalidUsernameCredentials");
                        showWarningToast({title: message});
                        setError("password", {message});
                        setFocus("password", {shouldSelect: true});
                        return;

                    case ErrorCode.RATE_LIMITED: {
                        // 后端在验证账号锁前也可能已核销 Turnstile token，保守重置
                        if (captchaToken) {
                            resetActiveCaptcha();
                        }
                        const retryAfter = getRateLimitRetryAfterSeconds(error);
                        if (retryAfter !== null) {
                            setCooldownSeconds(retryAfter);
                        }
                        reportError(error, tCommonErrors, locale);
                        return;
                    }
                }
            }

            if (captchaToken) {
                resetActiveCaptcha();
            }
            reportError(error, tCommonErrors, locale);
        } finally {
            submittingRef.current = false;
        }
    });

    const waitingForCaptcha = captchaRequired && !captchaToken;
    const submitDisabled = isSubmitting || !isValid || waitingForCaptcha || isCoolingDown;


    return (
        <form onSubmit={onSubmit} noValidate={true} className={cn("flex flex-col gap-6", className)} {...props}>
            <FieldGroup>
                <div className="flex flex-col items-center gap-1 text-center">
                    <h1 className="text-2xl font-bold">{tAuth("title")}</h1>
                    <p className="text-sm text-balance text-muted-foreground">
                        {tAuth("subtitle")}
                    </p>
                </div>
                <Field>
                    <FieldLabel htmlFor={identifier.name}>{tAuth("identifierLabel")}</FieldLabel>
                    <Input
                        id={identifier.name}
                        aria-invalid={errors.identifier ? true : undefined}
                        aria-describedby={errors.identifier ? identifierError : undefined}
                        autoCapitalize="none"
                        autoCorrect="off"
                        type="text"
                        placeholder={tAuth("identifierPlaceholder")}
                        autoComplete={isEmail ? "email" : "username"}
                        disabled={isSubmitting}
                        {...identifier}
                        required
                    />
                    <FieldError id={identifierError} errors={[errors.identifier]}/>
                </Field>
                <Field>
                    <div className="flex items-center">
                        <FieldLabel htmlFor={password.name}>{tAuth("passwordLabel")}</FieldLabel>
                    </div>
                    <Input
                        id={password.name}
                        aria-invalid={errors.password ? true : undefined}
                        aria-describedby={errors.password ? passwordError : undefined}
                        type="password"
                        autoComplete="current-password"
                        placeholder={tAuth("passwordPlaceholder")}
                        disabled={isSubmitting}
                        {...password}
                        required
                    />
                    <FieldError id={passwordError} errors={[errors.password]}/>
                </Field>

                {captchaRequired && (
                    <div className="flex flex-col items-center gap-2">
                        {captchaStatus === "loading" && (
                            <p className="flex items-center gap-2 text-xs text-muted-foreground">
                                <Spinner aria-hidden="true"/>
                                {tAuth("captchaLoading")}
                            </p>
                        )}
                        <div ref={captchaSlot} className="flex justify-center"/>
                        {captchaStatus === "error" && (
                            <div className="flex items-center gap-2 text-xs text-destructive">
                                <span>{tAuth("captchaLoadFailed")}</span>
                                <Button
                                    type="button"
                                    variant="ghost"
                                    size="sm"
                                    onClick={handleRetryCaptcha}
                                >
                                    {tAuth("captchaRetry")}
                                </Button>
                            </div>
                        )}
                    </div>
                )}

                <Field>
                    <Button type="submit" className="tabular-nums" disabled={submitDisabled}>
                        {isSubmitting ? (
                            <>
                                <Spinner aria-hidden="true" data-icon="inline-start"/>
                                {tAuth("submitting")}
                            </>
                        ) : isCoolingDown ? (
                            tAuth("retryIn", {duration: formatCountdownClock(cooldownSeconds)})
                        ) : (
                            tAuth("login")
                        )}
                    </Button>
                </Field>
            </FieldGroup>
        </form>
    )
}
