package org.dsqrwym.langora.infrastructure.web.dto;

import org.dsqrwym.langora.infrastructure.web.ErrorCode;
import org.jspecify.annotations.Nullable;

public record ValidationErrorDetail(String field, ErrorCode code, @Nullable String message) {}
