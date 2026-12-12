package com.ruda.wcp.module.content.notice.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.module.content.notice.mapper.NoticeMapper;
import com.ruda.wcp.module.content.notice.model.Notice;

/** 사용자 공지 화면의 실제 Controller → Service → H2 조회 및 관리자 경계 회귀 검증. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class PortalNoticeIntegrationTest {

    private static final String URL = "/api/portal/notices";
    private static final String TITLE = "HTML5-notice-regression";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private NoticeMapper noticeMapper;

    @Test
    void anonymousCannotReadNotices() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URL + "/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void readerSeesOnlyPublishedNoticesEvenWhenRequestingHiddenStatus() throws Exception {
        Notice published = insert("PUBLISHED");
        insert("HIDDEN");

        mockMvc.perform(get(URL).with(user("reader"))
                        .param("title", TITLE).param("statusCode", "HIDDEN").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].noticeId").value(published.getNoticeId()))
                .andExpect(jsonPath("$.data.content[0].status").value("PUBLISHED"));
    }

    @Test
    void readerCanOpenPublishedNoticeButNotHiddenNotice() throws Exception {
        Notice published = insert("PUBLISHED");
        Notice hidden = insert("HIDDEN");

        mockMvc.perform(get(URL + "/{id}", published.getNoticeId()).with(user("reader")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.body").value("<script>not executable</script>\n안내"))
                .andExpect(jsonPath("$.data.views").value(1));
        mockMvc.perform(get(URL + "/{id}", hidden.getNoticeId()).with(user("reader")))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidSearchIsRejectedAndAdminApiRemainsForbidden() throws Exception {
        mockMvc.perform(get(URL).with(user("reader")).param("size", "101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).with(user("reader")).param("title", "x".repeat(101)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL + "/0").with(user("reader")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/content/notices").with(user("reader")))
                .andExpect(status().isForbidden());
    }

    private Notice insert(String status) {
        Notice notice = new Notice();
        notice.setCategoryNm("시스템");
        notice.setNoticeTitle(TITLE);
        notice.setNoticeCntnt("<script>not executable</script>\n안내");
        notice.setPinYn("N");
        notice.setNoticeStatusCode(status);
        notice.markCreatedBy("admin");
        noticeMapper.insertNotice(notice);
        return notice;
    }
}
