package org.dsqrwym.langora.site.controller;

import org.dsqrwym.langora.infrastructure.web.exception.NotFoundException;
import org.dsqrwym.langora.site.dto.SiteContactDto;
import org.dsqrwym.langora.site.dto.SiteDto;
import org.dsqrwym.langora.site.dto.SiteLocation;
import org.dsqrwym.langora.site.dto.SiteSocialLinkDto;
import org.dsqrwym.langora.site.service.SiteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SiteController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class SiteControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SiteService siteService;

    @Test
    void returnsSitePayloadWhenLangProvidedOrOmitted() throws Exception {
        final SiteDto enDto = sampleDto("Langora Weekend Chinese School", "School Calendar");
        final SiteDto zhDto = sampleDto("朗语社周末中文学校", "家长校历");
        given(siteService.getSiteData("en")).willReturn(enDto);
        given(siteService.getSiteData(null)).willReturn(zhDto);

        mockMvc.perform(get("/public/site").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.schoolName").value("Langora Weekend Chinese School"))
                .andExpect(jsonPath("$.data.showHeaderSchoolName").value(true))
                .andExpect(jsonPath("$.data.location.latitude").value(40.416775))
                .andExpect(jsonPath("$.data.location.mapUrl").value(nullValue()))
                .andExpect(jsonPath("$.data.socialLinks[0].platform").value("WECHAT"))
                .andExpect(jsonPath("$.data.socialLinks[1].label").value("School Calendar"));

        mockMvc.perform(get("/public/site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schoolName").value("朗语社周末中文学校"));
    }

    @Test
    void trimsAndLowercasesLangInLangQueryBeforeCallingService() throws Exception {
        given(siteService.getSiteData("zh")).willReturn(sampleDto("朗语社周末中文学校", "家长校历"));

        mockMvc.perform(get("/public/site").param("lang", " ZH "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schoolName").value("朗语社周末中文学校"));

        then(siteService).should().getSiteData("zh");
    }

    @Test
    void rejectsEmptyBlankOrMalformedLangWith400() throws Exception {
        for (final String invalidLang : List.of("", "   ", "a", "zh-hans-cn-x", "zh_CN")) {
            mockMvc.perform(get("/public/site").param("lang", invalidLang))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        }
    }

    @Test
    void returns404WhenSiteNotInitialized() throws Exception {
        given(siteService.getSiteData(null)).willThrow(new NotFoundException());

        mockMvc.perform(get("/public/site"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private static SiteDto sampleDto(final String schoolName, final String otherLabel) {
        return new SiteDto(
                schoolName,
                true,
                null,
                "Where heritage language stays alive, one weekend at a time.",
                "Demo site · All school details, contacts, and links are fictional",
                "Saturdays 10:00 – 14:00",
                new SiteContactDto(
                        "hello@demo-school.example.org",
                        "+34 000 000 000",
                        "Calle de la Brisa 18",
                        "Edificio Norte, Planta 2",
                        "Madrid",
                        "Madrid",
                        "28000",
                        "ES",
                        "Europe/Madrid"
                ),
                new SiteLocation(40.416775, -3.70379, null),
                List.of(
                        new SiteSocialLinkDto("WECHAT", null, "langora_demo_id", null, null),
                        new SiteSocialLinkDto("OTHER", "https://example.org/parents-calendar", null, otherLabel, null)
                )
        );
    }
}
