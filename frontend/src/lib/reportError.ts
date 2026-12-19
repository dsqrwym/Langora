import {showErrorToast, showWarningToast} from "@/lib/toast-manager";
import {ApiError, type AppError, NetworkError, RequestTimeoutError} from "@/lib/api/api-types";
import {type CommonErrorTranslator, getCommonErrorString} from "@/lib/api/api-error-i18n";
import {ErrorCode} from "@/lib/api/api-error-codes";

type ErrorPresentation = {
    type: "warning" | "error";
    showTraceCode: boolean;
}

function classifyError(error: AppError): ErrorPresentation {
    if (error instanceof NetworkError || error instanceof RequestTimeoutError) {
        return {type: "warning", showTraceCode: false};
    }

    if (error instanceof ApiError) {
        switch (error.code) {
            case ErrorCode.RATE_LIMITED:
            case ErrorCode.AUTH_ACCESS_TOKEN_INVALID:
            case ErrorCode.AUTH_REFRESH_TOKEN_MISSING:
            case ErrorCode.AUTH_REFRESH_TOKEN_INVALID:
            case ErrorCode.AUTH_SESSION_REVOKED:
            case ErrorCode.AUTH_SESSION_EXPIRED:
            case ErrorCode.AUTH_REFRESH_REUSED:
            case ErrorCode.AUTH_CSRF_INVALID:
                return {type: "warning", showTraceCode: false};

            case ErrorCode.ACCESS_DENIED:
            case ErrorCode.AUTH_ACCOUNT_DISABLED:
                return {type: "error", showTraceCode: false};

            default:
                // INTERNAL_ERROR 前后端契约与未知错误码展示追踪码便于排查
                return {type: "error", showTraceCode: true};
        }
    }

    // InvalidResponseError / UnexpectedError
    return {type: "error", showTraceCode: true};
}

export function reportError(error: AppError, t: CommonErrorTranslator, locale: string): void {
    const title = getCommonErrorString(error, t, locale);
    const {type, showTraceCode} = classifyError(error);

    if (type === "warning") {
        console.warn("[api-warning]", title, error);
        showWarningToast({title});
        return;
    }

    console.error("[api-error]", title, error);
    const code = error instanceof ApiError ? (error.traceId ?? error.code) : error.kind;

    showErrorToast({
        title,
        description: showTraceCode ? t("errorCode", {code}) : undefined,
    });
}