package com.ruda.wcp.module.platform.approval.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 기안 작성 → 임시저장·복원 → 상신 → 승인·반려·회수 흐름을 H2(실제 SQL·트랜잭션)로 검증한다.
 * 기안자 developer, 결재자 general(1단계)·admin(2단계), 참조 mgmt.head. 테스트 데이터는 트랜잭션 롤백으로 정리된다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class ApprovalFlowIntegrationTest {
    private static final String BASE = "/api/platform/approvals";
    private static final String DRAFTER = "developer";
    private static final String APPROVER1 = "general";
    private static final String APPROVER2 = "admin";
    private static final String CC = "mgmt.head";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void forms() {
        // 테스트용 양식: 일반(전결 가능 직책 TEST_LEAD), 휴가(연동 LEAVE). 이미 있으면 건너뛴다.
        for (String[] f : new String[][] {{"T_GENERAL", "테스트 품의서", "GEN", "TEST_LEAD"}, {"T_LEAVE", "테스트 휴가", "LEAVE", null}}) {
            jdbc.update("INSERT INTO tb_aprv_form(form_code, form_nm, aprv_type_code, sort_ordr, use_yn, biz_link_type, delegate_role, created_by, updated_by) "
                    + "SELECT ?, ?, 'WORK', 90, 'Y', ?, ?, 'test', 'test' WHERE NOT EXISTS (SELECT 1 FROM tb_aprv_form WHERE form_code = ?)",
                    f[0], f[1], f[2], f[3], f[0]);
        }
    }

    private long userId(String login) {
        return jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id = ?", Long.class, login);
    }

    private Map<String, Object> body(boolean draft, String formCode, List<Map<String, Object>> lines) {
        return new java.util.LinkedHashMap<>(Map.of("type", "WORK", "title", "통합 테스트 문서", "content", "본문", "draft", draft,
                "formCode", formCode, "lines", lines));
    }

    private List<Map<String, Object>> twoStepLine() {
        return List.of(Map.of("userId", userId(APPROVER1), "type", "APPR"), Map.of("userId", userId(APPROVER2), "type", "APPR"),
                Map.of("userId", userId(CC), "type", "CC"));
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req, String login, Object content) throws Exception {
        if (content != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(content));
        return mvc.perform(req.with(user(login)).with(csrf()));
    }

    private JsonNode data(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).path("data");
    }

    @Test
    void formsAreListedWithDelegateRole() throws Exception {
        send(get(BASE + "/forms"), DRAFTER, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code=='T_GENERAL')].delegateRole").value("TEST_LEAD"));
    }

    @Test
    void draftRestoreAutosaveAndDuplicateSubmit() throws Exception {
        JsonNode saved = data(send(post(BASE), DRAFTER, body(true, "T_GENERAL", twoStepLine())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT")));
        long id = saved.path("id").asLong();

        // 불러오기: 기안자만 볼 수 있다(결재선 구성원도 임시저장은 못 본다)
        send(get(BASE + "/{id}", id), DRAFTER, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.formCode").value("T_GENERAL")).andExpect(jsonPath("$.data.line.length()").value(3))
                .andExpect(jsonPath("$.data.line[2].type").value("CC"));
        send(get(BASE + "/{id}", id), APPROVER1, null).andExpect(status().isNotFound());

        // 자동 저장 2회(같은 문서를 갱신, version 증가) + 낡은 version 은 거부
        Map<String, Object> edit = body(true, "T_GENERAL", twoStepLine());
        edit.put("title", "수정한 제목");
        send(put(BASE + "/{id}", id).param("version", "0"), DRAFTER, edit).andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(1));
        send(put(BASE + "/{id}", id).param("version", "1"), DRAFTER, edit).andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(2));
        send(put(BASE + "/{id}", id).param("version", "1"), DRAFTER, edit).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("APR_006"));
        send(put(BASE + "/{id}", id).param("version", "2"), APPROVER1, edit).andExpect(status().isNotFound()); // 남의 임시저장

        // 상신 전환 후 같은 요청을 다시 보내면(중복 상신) 거부된다
        edit.put("draft", false);
        send(put(BASE + "/{id}", id).param("version", "2"), DRAFTER, edit).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PROGRESS"));
        send(put(BASE + "/{id}", id).param("version", "3"), DRAFTER, edit).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("APR_003"));
        send(get(BASE + "/{id}", id), APPROVER1, null).andExpect(status().isOk()).andExpect(jsonPath("$.data.currStepNo").value(1))
                .andExpect(jsonPath("$.data.totStepCnt").value(2));
    }

    @Test
    void approveThroughAllStepsCompletesDocument() throws Exception {
        long id = submit(body(false, "T_GENERAL", twoStepLine()));
        // 대기함: 1단계 결재자만 보인다. 2단계·참조자·기안자에게는 아직 없다
        send(get(BASE + "/waiting"), APPROVER1, null).andExpect(jsonPath("$.data[?(@.id==" + id + ")]").isNotEmpty());
        send(get(BASE + "/waiting"), APPROVER2, null).andExpect(jsonPath("$.data[?(@.id==" + id + ")]").isEmpty());
        send(get(BASE + "/waiting"), CC, null).andExpect(jsonPath("$.data[?(@.id==" + id + ")]").isEmpty());
        send(patch(BASE + "/{id}/decision", id), APPROVER2, Map.of("decision", "APPROVE", "comment", "", "version", 0)).andExpect(status().isForbidden());

        send(patch(BASE + "/{id}/decision", id), APPROVER1, Map.of("decision", "APPROVE", "comment", "1단계 승인", "version", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PROGRESS")).andExpect(jsonPath("$.data.version").value(1));
        send(get(BASE + "/waiting"), APPROVER2, null).andExpect(jsonPath("$.data[?(@.id==" + id + ")]").isNotEmpty());
        send(patch(BASE + "/{id}/decision", id), APPROVER2, Map.of("decision", "APPROVE", "comment", "최종 승인", "version", 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"));
        // 참조자는 대기함에 걸리지 않고(위), 완료 후 상세는 열람할 수 있다. 처리 이후 같은 요청은 거부된다
        send(get(BASE + "/{id}", id), CC, null).andExpect(status().isOk()).andExpect(jsonPath("$.data.docNo").isNotEmpty());
        send(patch(BASE + "/{id}/decision", id), APPROVER2, Map.of("decision", "APPROVE", "comment", "", "version", 2)).andExpect(status().isConflict());
    }

    @Test
    void rejectNeedsCommentAndWithdrawOnlyBeforeDecision() throws Exception {
        long rejected = submit(body(false, "T_GENERAL", twoStepLine()));
        send(patch(BASE + "/{id}/decision", rejected), APPROVER1, Map.of("decision", "REJECT", "comment", " ", "version", 0))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("APR_005"));
        send(patch(BASE + "/{id}/decision", rejected), APPROVER1, Map.of("decision", "REJECT", "comment", "보완 필요", "version", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("REJECTED"));

        long withdrawn = submit(body(false, "T_GENERAL", twoStepLine()));
        send(patch(BASE + "/{id}/withdraw", withdrawn).param("version", "0"), APPROVER1, null).andExpect(status().isConflict()); // 남의 문서
        send(patch(BASE + "/{id}/withdraw", withdrawn).param("version", "0"), DRAFTER, null).andExpect(status().isOk());

        long started = submit(body(false, "T_GENERAL", twoStepLine()));
        send(patch(BASE + "/{id}/decision", started), APPROVER1, Map.of("decision", "APPROVE", "comment", "", "version", 0)).andExpect(status().isOk());
        send(patch(BASE + "/{id}/withdraw", started).param("version", "1"), DRAFTER, null).andExpect(status().isConflict()); // 결재 시작 후 회수 불가
    }

    @Test
    void delegateSkipsRemainingStepsOnlyWhenRoleMatches() throws Exception {
        // 직책이 맞지 않으면 전결 지정 자체가 거부된다
        List<Map<String, Object>> denied = List.of(Map.of("userId", userId(APPROVER1), "type", "APPR", "delegate", true), Map.of("userId", userId(APPROVER2), "type", "APPR"));
        send(post(BASE), DRAFTER, body(false, "T_GENERAL", denied)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("APR_009"));

        jdbc.update("UPDATE tb_employee SET duty_code = 'TEST_LEAD' WHERE employee_id = (SELECT employee_id FROM tb_user WHERE login_id = ?)", APPROVER1);
        long id = submit(body(false, "T_GENERAL", denied));
        send(patch(BASE + "/{id}/decision", id), APPROVER1, Map.of("decision", "APPROVE", "comment", "전결", "version", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("APPROVED"));
        send(get(BASE + "/{id}", id), DRAFTER, null).andExpect(jsonPath("$.data.line[1].status").value("SKIP"));
    }

    @Test
    void leaveFormCreatesSourceTaskAndWithdrawCancelsIt() throws Exception {
        LocalDate start = LocalDate.now().plusDays(30);
        Map<String, Object> req = body(false, "T_LEAVE", List.of(Map.of("userId", userId(APPROVER1), "type", "APPR")));
        req.put("formData", Map.of("type", "ANNUAL", "startDate", start.toString(), "endDate", start.toString(), "reason", "개인 사유"));
        req.put("resourceId", "9999"); // 요청이 보낸 원천 ID 는 무시되고 서버가 만든 값으로 연결된다
        long id = submit(req);
        Long leaveId = jdbc.queryForObject("SELECT leave_req_id FROM tb_leave_request WHERE aprv_doc_id = ?", Long.class, id);
        send(get(BASE + "/{id}", id), DRAFTER, null).andExpect(jsonPath("$.data.formData.startDate").value(start.toString()));
        org.junit.jupiter.api.Assertions.assertEquals(String.valueOf(leaveId),
                jdbc.queryForObject("SELECT resource_id FROM tb_aprv_doc WHERE aprv_doc_id = ?", String.class, id));
        org.junit.jupiter.api.Assertions.assertEquals("REQUESTED", jdbc.queryForObject("SELECT status_code FROM tb_leave_request WHERE leave_req_id = ?", String.class, leaveId));

        send(patch(BASE + "/{id}/withdraw", id).param("version", "0"), DRAFTER, null).andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals("CANCELED", jdbc.queryForObject("SELECT status_code FROM tb_leave_request WHERE leave_req_id = ?", String.class, leaveId));
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        send(post(BASE), DRAFTER, body(false, "NO_SUCH_FORM", twoStepLine())).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("APR_008"));
        send(post(BASE), DRAFTER, body(false, "T_GENERAL", List.of())).andExpect(status().isBadRequest()); // 결재선 없음(기본 결재선도 없을 때)
        send(post(BASE), DRAFTER, body(false, "T_GENERAL", List.of(Map.of("userId", userId(CC), "type", "CC")))).andExpect(status().isBadRequest()); // 참조만 있음
        send(post(BASE), DRAFTER, body(false, "T_GENERAL", List.of(Map.of("userId", userId(DRAFTER), "type", "APPR")))).andExpect(status().isBadRequest()); // 본인 지정
        send(post(BASE), DRAFTER, body(false, "T_GENERAL", List.of(Map.of("userId", userId(CC), "type", "XXX")))).andExpect(status().isBadRequest()); // 잘못된 유형
        Map<String, Object> leave = body(false, "T_LEAVE", List.of(Map.of("userId", userId(APPROVER1), "type", "APPR")));
        send(post(BASE), DRAFTER, leave).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("APR_010")); // 휴가 기간 누락
        send(get(BASE + "/{id}", 999999999L), DRAFTER, null).andExpect(status().isNotFound());
    }

    private long submit(Map<String, Object> request) throws Exception {
        return data(send(post(BASE), DRAFTER, request).andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("PROGRESS"))).path("id").asLong();
    }
}
