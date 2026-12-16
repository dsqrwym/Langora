package org.dsqrwym.langora.site.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.dsqrwym.langora.infrastructure.ratelimit.RateLimitRules;
import org.dsqrwym.langora.infrastructure.ratelimit.web.RateLimited;
import org.dsqrwym.langora.infrastructure.web.ApiResponse;
import org.dsqrwym.langora.infrastructure.web.dto.LangQuery;
import org.dsqrwym.langora.site.dto.SiteDto;
import org.dsqrwym.langora.site.service.SiteService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public/site")
@RequiredArgsConstructor
public class SiteController {
    private final SiteService siteService;

    @GetMapping
    @RateLimited(RateLimitRules.PUBLIC_READ)
    public ApiResponse<SiteDto> getSite(
            @Valid @ParameterObject final LangQuery query
    ) {
        return ApiResponse.ok(siteService.getSiteData(query.lang()));
    }
}
