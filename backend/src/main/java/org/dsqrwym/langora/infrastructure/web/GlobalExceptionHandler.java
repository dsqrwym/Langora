package org.dsqrwym.langora.infrastructure.web;

import jakarta.validation.ConstraintViolationException;
import org.dsqrwym.langora.infrastructure.web.dto.ParamErrorDetail;
import org.dsqrwym.langora.infrastructure.web.dto.RateLimitErrorDetail;
import org.dsqrwym.langora.infrastructure.web.dto.ValidationErrorDetail;
import org.dsqrwym.langora.infrastructure.web.exception.BusinessException;
import org.dsqrwym.langora.infrastructure.web.exception.RateLimitedException;
import org.jooq.exception.DataAccessException;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    /**
     * Cath all exceptions for Spring MVC built-ins.
     * <p>
     * 统一处理 Spring MVC 内置异常，转换成 ApiResponse 错误契约。
     *
     * @param ex      the exception to handle
     * @param headers the headers to be written to the response
     * @param status  the selected response status
     * @param request the current request
     * @return the response entity
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        final HttpStatus resolvedStatus = HttpStatus.resolve(status.value());
        final HttpStatus responseStatus = resolvedStatus != null ? resolvedStatus : HttpStatus.INTERNAL_SERVER_ERROR;

        return ResponseEntity.status(responseStatus).headers(headers).body(
                ApiResponse.error(responseStatus, ErrorCode.fromHttpStatus(responseStatus), null)
        );
    }

    /**
     * Bean Validation on @RequestBody
     * data: {"field": "field_name", "code": "VALIDATION_*"}
     * <p>
     * 处理 @RequestBody 的 Bean Validation 失败。
     *
     * @param ex      the exception to handle
     * @param headers the headers to be written to the response
     * @param status  the selected response status
     * @param request the current request
     * @return the response entity
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        final List<ValidationErrorDetail> details = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> details.add(
                new ValidationErrorDetail(error.getField(), validationCode(error.getCode()), error.getDefaultMessage())
        ));
        ex.getBindingResult().getGlobalErrors().forEach(error -> details.add(
                new ValidationErrorDetail("$request", validationCode(error.getCode()), error.getDefaultMessage())
        ));

        return ResponseEntity.status(status).headers(headers).body(
                ApiResponse.error(status, ErrorCode.VALIDATION_FAILED, details)
        );
    }

    /**
     * RequestParam, PathVariable validation
     * <p>
     * 处理 @RequestParam / @PathVariable 等方法参数校验失败。
     *
     * @param ex      the exception to handle
     * @param headers the headers to be written to the response
     * @param status  the selected response status
     * @param request the current request
     * @return the response entity
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        final List<ParamErrorDetail> details = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> {
            final String param = String.valueOf(result.getMethodParameter().getParameterName());
            result.getResolvableErrors().forEach(error -> {
                // Spring's DefaultMessageCodesResolver puts the bare constraint name like "Min", "Pattern"
                final String[] codes = error.getCodes();
                // MessageSourceResolvable.getCodes() 最后一个元素就是约束注解短名
                final String constraintName = (codes != null && codes.length > 0)
                        ? codes[codes.length - 1]
                        : null;
                details.add(new ParamErrorDetail(param, validationCode(constraintName)));
            });
        });

        return ResponseEntity.status(status).headers(headers).body(
                ApiResponse.error(status, ErrorCode.VALIDATION_FAILED, details)
        );
    }

    /**
     * Method level validation @Validated
     * <p>
     * 处理 @Validated 方法级校验失败。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Object>> onConstraintViolation(ConstraintViolationException ex) {
        List<ValidationErrorDetail> details = ex.getConstraintViolations().stream()
                .map(error -> new ValidationErrorDetail(
                        error.getPropertyPath().toString(),
                        validationCode(error.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()),
                        error.getMessage()
                )).toList();

        return ResponseEntity.badRequest().body(
                ApiResponse.error(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, details)
        );
    }

    /**
     * Business exception
     * <p>
     * 处理业务异常（4xx），直接使用异常携带的 status/code。
     *
     * @param ex the exception to handle
     * @return the response entity
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<@Nullable Void>> onBusinessException(BusinessException ex) {
        return ResponseEntity.status(ex.status).body(
                ApiResponse.error(ex.status, ex.code, null)
        );
    }

    /**
     * Access denied throw from controllers
     * <p>
     * 处理控制器抛出的权限不足异常。
     *
     * @return the response entity
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<@Nullable Void>> onAccessDeniedException() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                ApiResponse.error(HttpStatus.FORBIDDEN, ErrorCode.ACCESS_DENIED, null)
        );
    }

    @ExceptionHandler(RateLimitedException.class)
    public ResponseEntity<ApiResponse<RateLimitErrorDetail>> onRateLimited(RateLimitedException ex) {
        return ResponseEntity.status(ex.status)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.retryAfterSeconds))
                .body(ApiResponse.error(ex.status, ex.code, new RateLimitErrorDetail(ex.retryAfterSeconds)));
    }

    /**
     * jOOQ translates exceptions thrown by {@code ConnectionProvider.acquire()} into its own
     * {@code DataAccessException}, so a bulkhead rejection may reach MVC wrapped
     */
    @ExceptionHandler({DataAccessException.class, org.springframework.dao.DataAccessException.class})
    public ResponseEntity<? extends ApiResponse<?>> onDataAccess(RuntimeException ex) {
        final RateLimitedException limitedException = findRateLimited(ex);
        if (limitedException != null) {
            return onRateLimited(limitedException);
        }

        logger.error("Database access failure", ex);
        return ResponseEntity.internalServerError().body(
                ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, null)
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<@Nullable Void>> onUnknownException(Exception ex) {
        logger.error("Unknown exception", ex);
        return ResponseEntity.internalServerError().body(
                ApiResponse.error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR, null)
        );
    }

    private static ErrorCode validationCode(@Nullable String constraintName) {
        if (constraintName == null) {
            return ErrorCode.VALIDATION_INVALID_VALUE;
        }

        return switch (constraintName) {
            case "NotBlank", "NotEmpty", "NotNull" -> ErrorCode.VALIDATION_REQUIRED;
            case "Size", "Length" -> ErrorCode.VALIDATION_LENGTH_OUT_OF_RANGE;
            case "AssertTrue", "AssertFalse" -> ErrorCode.VALIDATION_INVALID_COMBINATION;
            case "Email", "Pattern", "UUID", "AdminUsername", "StrongPassword" -> ErrorCode.VALIDATION_INVALID_FORMAT;
            default -> ErrorCode.VALIDATION_INVALID_VALUE;
        };
    }

    private static @Nullable RateLimitedException findRateLimited(final Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof RateLimitedException limited) {
                return limited;
            }
        }
        return null;
    }
}
