package org.dsqrwym.langora.infrastructure.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dsqrwym.langora.infrastructure.counter.WindowCounterStore;
import org.dsqrwym.langora.infrastructure.web.exception.RateLimitedException;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RequiredArgsConstructor
public class RateLimitService {
    private static final String DEFAULT_KEY_NAME = "default";
    public static final int ALLOWED = 0;

    private final RateLimitProperties properties;
    private final WindowCounterStore store;

    private final Set<RateLimitRules> warnedMissingRules = ConcurrentHashMap.newKeySet();

    public void enforce(final @Nullable RateLimitRules ruleKey, final String subject) {
        final int retryAfterSeconds = tryEnforce(ruleKey, subject);
        if (retryAfterSeconds > ALLOWED) {
            throw new RateLimitedException(retryAfterSeconds);
        }
    }

    public int tryEnforce(final @Nullable RateLimitRules ruleKey, final String subject) {
        if (!properties.enabled()) {
            return ALLOWED;
        }
        final String keyPrefix;
        RateLimitRule rule;

        if (ruleKey == null) {
            keyPrefix = DEFAULT_KEY_NAME;
            rule = properties.defaultRule();
        } else {
            keyPrefix = ruleKey.keyName();
            rule = properties.rules().get(ruleKey);
            if (rule == null) {
                rule = properties.defaultRule();
                // if this set did not already contain the specified element
                if (warnedMissingRules.add(ruleKey)) {
                    log.warn("[RateLimit] Rule '{}' not found in langora.rate-limit.rules, using default ({}/{})",
                            keyPrefix, rule.limit(), rule.window());
                }
            }
        }

        final WindowCounterStore.WindowCount count = store.tryAcquire(keyPrefix + ":" + subject, rule.limit(), rule.window());
        if (count.count() > rule.limit()) {
            return RateLimitedException.toRetryAfterSeconds(count.retryAfter());
        }

        return ALLOWED;
    }
}
