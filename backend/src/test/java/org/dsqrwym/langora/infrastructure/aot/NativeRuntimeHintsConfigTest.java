package org.dsqrwym.langora.infrastructure.aot;

import org.junit.jupiter.api.Test;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.TypeHint;
import org.springframework.aot.hint.TypeReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeRuntimeHintsConfigTest {

    @Test
    void registersHibernateUuidValidatorForReflection() {
        RuntimeHints hints = new RuntimeHints();
        new NativeRuntimeHintsConfig.AppRuntimeHintsRegistrar().registerHints(hints, getClass().getClassLoader());

        TypeHint hint = hints.reflection().getTypeHint(TypeReference.of(
                "org.hibernate.validator.internal.constraintvalidators.hv.UUIDValidator"));

        assertNotNull(hint);
        assertTrue(hint.getMemberCategories().contains(MemberCategory.INVOKE_DECLARED_CONSTRUCTORS));
    }
}
