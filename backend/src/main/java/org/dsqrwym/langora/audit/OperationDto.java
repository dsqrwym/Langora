package org.dsqrwym.langora.audit;

import lombok.Data;
import org.dsqrwym.langora.infrastructure.jooq.enums.OperationLogAction;
import org.dsqrwym.langora.infrastructure.jooq.enums.OperationLogActorType;
import org.dsqrwym.langora.infrastructure.jooq.enums.OperationLogResourceType;
import org.jooq.JSONB;
import org.jspecify.annotations.Nullable;

import java.time.Instant;

@Data
public class OperationDto {
    private OperationLogActorType actorType;
    private @Nullable String actorId;
    private @Nullable String actorDisplayName;
    private OperationLogAction action;
    private OperationLogResourceType resourceType;
    private @Nullable String resourceId;
    private @Nullable String resourceDisplayName;
    private @Nullable OperationLogActorType targetType;
    private @Nullable String targetId;
    private @Nullable String targetDisplayName;
    private @Nullable JSONB beforeData;
    private @Nullable JSONB afterData;
    private @Nullable String ipAddress;
    private @Nullable String userAgent;
    private Instant createdAt;

    public OperationDto(
            OperationLogActorType actorType,
            OperationLogAction action,
            OperationLogResourceType resourceType,
            Instant createdAt
    ) {
        this.actorType = actorType;
        this.action = action;
        this.resourceType = resourceType;
        this.createdAt = createdAt;
    }

    public static OperationDto system(
            OperationLogAction action,
            OperationLogResourceType resourceType,
            Instant createdAt
    ) {
        return new OperationDto(
                OperationLogActorType.SYSTEM,
                action,
                resourceType,
                createdAt
        );
    }
}
