package com.ruda.wcp.module.master.commoncode.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.master.commoncode.CommonCodeErrorCode;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupCreateRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupUpdateRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupResponse;
import com.ruda.wcp.module.master.commoncode.mapper.CommonCodeMapper;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

@ExtendWith(MockitoExtension.class)
class CommonCodeServiceTest {

    private static final Long NEW_ID = 10L;

    @Mock
    private CommonCodeMapper commonCodeMapper;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private CommonCodeService commonCodeService;

    @Test
    @DisplayName("목록: 건수가 0이면 목록 SQL 을 실행하지 않는다")
    void emptyListSkipsSelect() {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        given(commonCodeMapper.countCodeGroupList(condition)).willReturn(0L);

        PageResponse<CodeGroupResponse> page = commonCodeService.getCodeGroups(condition);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalPages()).isZero();
        verify(commonCodeMapper, never()).selectCodeGroupList(any());
    }

    @Test
    @DisplayName("등록: 로그인 사용자를 생성자·수정자로 저장하고, 발급된 PK 로 다시 조회한다")
    void createSetsAuditUser() {
        given(commonCodeMapper.countCodeGroupByCode("NEW_GRP")).willReturn(0);
        given(currentUserProvider.getLoginId()).willReturn("admin");
        willAnswer(invocation -> {
            invocation.<CodeGroup>getArgument(0).setCodeGrpId(NEW_ID);
            return 1;
        }).given(commonCodeMapper).insertCodeGroup(any());
        given(commonCodeMapper.selectCodeGroup(NEW_ID)).willReturn(Optional.of(codeGroup(NEW_ID, "NEW_GRP")));

        CodeGroupResponse response = commonCodeService.createCodeGroup(createRequest("NEW_GRP"));

        ArgumentCaptor<CodeGroup> captor = ArgumentCaptor.forClass(CodeGroup.class);
        verify(commonCodeMapper).insertCodeGroup(captor.capture());
        assertThat(captor.getValue().getCodeGrpCode()).isEqualTo("NEW_GRP");
        assertThat(captor.getValue().getCreatedBy()).isEqualTo("admin");
        assertThat(captor.getValue().getUpdatedBy()).isEqualTo("admin");
        assertThat(response.codeGrpId()).isEqualTo(NEW_ID);
    }

    @Test
    @DisplayName("등록: 이미 있는 코드그룹 코드면 CMC_002, 저장하지 않는다")
    void createDuplicated() {
        given(commonCodeMapper.countCodeGroupByCode("USE_YN")).willReturn(1);

        assertThatThrownBy(() -> commonCodeService.createCodeGroup(createRequest("USE_YN")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(CommonCodeErrorCode.CODE_GROUP_DUPLICATED);
        verify(commonCodeMapper, never()).insertCodeGroup(any());
    }

    @Test
    @DisplayName("수정: 대상이 없으면 CMC_001")
    void updateNotFound() {
        given(currentUserProvider.getLoginId()).willReturn("admin");
        given(commonCodeMapper.updateCodeGroup(any())).willReturn(0);

        assertThatThrownBy(() -> commonCodeService.updateCodeGroup(999L, new CodeGroupUpdateRequest()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(CommonCodeErrorCode.CODE_GROUP_NOT_FOUND);
    }

    @Test
    @DisplayName("삭제: 상세 코드가 있으면 CMC_003, 삭제하지 않는다")
    void deleteInUse() {
        given(commonCodeMapper.selectCodeGroup(2L)).willReturn(Optional.of(codeGroup(2L, "USER_STAT")));
        given(commonCodeMapper.countCodeByGroup(2L)).willReturn(3);

        assertThatThrownBy(() -> commonCodeService.deleteCodeGroup(2L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(CommonCodeErrorCode.CODE_GROUP_IN_USE);
        verify(commonCodeMapper, never()).deleteCodeGroup(any());
    }

    private static CodeGroupCreateRequest createRequest(String codeGrpCode) {
        CodeGroupCreateRequest request = new CodeGroupCreateRequest();
        request.setCodeGrpCode(codeGrpCode);
        request.setCodeGrpNm("이름");
        request.setUseYn("Y");
        return request;
    }

    private static CodeGroup codeGroup(Long codeGrpId, String codeGrpCode) {
        CodeGroup codeGroup = new CodeGroup();
        codeGroup.setCodeGrpId(codeGrpId);
        codeGroup.setCodeGrpCode(codeGrpCode);
        codeGroup.setCodeGrpNm("이름");
        codeGroup.setUseYn("Y");
        return codeGroup;
    }
}
