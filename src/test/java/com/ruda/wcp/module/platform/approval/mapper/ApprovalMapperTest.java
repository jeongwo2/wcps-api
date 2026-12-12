package com.ruda.wcp.module.platform.approval.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;

import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.ApprovalLine;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ApprovalMapperTest {
    @Autowired
    private ApprovalMapper approvalMapper;
    @Autowired
    private com.ruda.wcp.shared.auth.UserIdMapper userIdMapper;

    @Test
    void insertSelectWaitAndWithdraw() {
        ApprovalDocument document = new ApprovalDocument();
        document.setAprvTypeCode("WORK");
        document.setTitle("배포 일정 변경");
        document.setContent("일정을 검토해 주세요.");
        document.setUrgentYn("N");
        document.setStatusCode("PROGRESS");
        document.setDrafterId(1001L);
        document.setVersion(0L);
        document.markCreatedBy("admin");
        assertThat(approvalMapper.insertDocument(document)).isEqualTo(1);

        ApprovalLine line = new ApprovalLine();
        line.setAprvDocId(document.getAprvDocId());
        line.setApproverId(1002L);
        line.setStepNo(1);
        line.setCreatedBy("admin");
        assertThat(approvalMapper.insertLine(line)).isEqualTo(1);

        assertThat(approvalMapper.selectWaitingDocuments(1002L))
                .extracting(ApprovalDocument::getAprvDocId).containsExactly(document.getAprvDocId());
        assertThat(approvalMapper.selectLines(document.getAprvDocId()))
                .extracting(ApprovalLine::getApproverId).containsExactly(1002L);
        assertThat(approvalMapper.withdrawDocument(document.getAprvDocId(), 1001L, 0L, "admin")).isEqualTo(1);
        assertThat(approvalMapper.selectDocument(document.getAprvDocId()).orElseThrow().getStatusCode())
                .isEqualTo("CANCEL");
    }

    @Test
    void approverValidationUsesActiveUsersOnly() {
        assertThat(userIdMapper.selectUserIdByLoginId("admin")).contains(1001L);
        assertThat(approvalMapper.countActiveUsers(List.of(1001L, 1002L))).isEqualTo(2);
        assertThat(approvalMapper.selectApprovers(1001L)).isNotEmpty()
                .allSatisfy(row -> assertThat(row.getLong("userId")).isNotEqualTo(1001L));
    }
}
