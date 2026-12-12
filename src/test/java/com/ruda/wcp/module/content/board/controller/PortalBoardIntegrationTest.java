package com.ruda.wcp.module.content.board.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 사용자 게시판 인증·작성자 경계와 H2 데이터 흐름 검증. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class PortalBoardIntegrationTest {
    private static final String BASE = "/api/portal/boards";
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObjectMapper json;

    @Test
    void postAndCommentLifecycleRespectsOwnershipAndVisibility() throws Exception {
        jdbc.update("INSERT INTO tb_board (sys_id, board_code, board_nm) SELECT sys_id, 'TEST_PORTAL', '테스트 게시판' FROM tb_sys WHERE sys_code = 'WCP'");
        Long boardId = jdbc.queryForObject("SELECT board_id FROM tb_board WHERE board_code = 'TEST_PORTAL'", Long.class);
        String input = json.writeValueAsString(new PostInput(boardId, "게시판 통합 테스트", "<script>텍스트</script>"));
        String response = mvc.perform(post(BASE + "/posts").with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(response).path("data").path("id").asLong();

        mvc.perform(get(BASE + "/posts").with(user("developer")).param("keyword", "게시판 통합 테스트").param("size", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].mine").value(false));
        mvc.perform(get(BASE + "/posts/{id}", id).with(user("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.body").value("<script>텍스트</script>"))
                .andExpect(jsonPath("$.data.mine").value(true));
        mvc.perform(put(BASE + "/posts/{id}", id).with(user("developer")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isForbidden());
        mvc.perform(delete(BASE + "/posts/{id}", id).with(user("developer")).with(csrf()))
                .andExpect(status().isForbidden());

        mvc.perform(post(BASE + "/posts/{id}/comments", id).with(user("developer")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"의견입니다\"}"))
                .andExpect(status().isOk());
        Long commentId = jdbc.queryForObject("SELECT comment_id FROM tb_board_comment WHERE post_id = ?", Long.class, id);
        mvc.perform(get(BASE + "/posts/{id}", id).with(user("developer")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.commentCount").value(1))
                .andExpect(jsonPath("$.data.comments[0].mine").value(true));
        mvc.perform(delete(BASE + "/posts/{id}/comments/{commentId}", id, commentId).with(user("admin")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(delete(BASE + "/posts/{id}/comments/{commentId}", id, commentId).with(user("developer")).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(put(BASE + "/posts/{id}", id).with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk());
        jdbc.update("UPDATE tb_board_post SET post_status_code = 'BLIND' WHERE post_id = ?", id);
        mvc.perform(get(BASE + "/posts/{id}", id).with(user("admin"))).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/posts").with(user("admin")).param("keyword", "게시판 통합 테스트"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(0));
    }

    @Test
    void unauthenticatedInvalidAndMissingCsrfRequestsAreRejected() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/posts").with(user("admin")).param("size", "101"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE + "/posts").with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"boardId\":1,\"title\":\" \",\"body\":\"내용\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE + "/posts").with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    private record PostInput(Long boardId, String title, String body) { }
}
