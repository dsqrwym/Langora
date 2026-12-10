package org.dsqrwym.langora.infrastructure.web.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

import static org.dsqrwym.langora.infrastructure.validation.FieldLimits.LANG_CODE_MAX_LENGTH;
import static org.dsqrwym.langora.infrastructure.validation.FieldLimits.LANG_CODE_MIN_LENGTH;

/**
 * BCP 47 language query parameters
 */
public record LangQuery(
        @Size(min = LANG_CODE_MIN_LENGTH, max = LANG_CODE_MAX_LENGTH)
        //BCP 47 language tag
        @Pattern(regexp = "^[a-z]{2,3}(?:-[a-z0-9]{2,8})*$")
        @Nullable
        String lang
) {
    public LangQuery{
        lang = lang == null ? null : lang.trim().toLowerCase(Locale.ROOT);
    }
}
