package org.dsqrwym.langora.infrastructure.ratelimit.web;

import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitRules;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {
    RateLimitRules value();

    RateLimitSubject subject() default RateLimitSubject.IP;
}
