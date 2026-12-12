package com.ruda.wcp.module.master.commoncode.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;

import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSortType;
import com.ruda.wcp.module.master.commoncode.model.Code;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

/**
 * local profile 의 H2(MODE=MariaDB) + database/migration DDL + db/local/h2_base_data.sql 로 SQL 을 검증한다.
 * PK 는 AUTO_INCREMENT 이므로 값을 가정하지 않고 업무 코드로 조회한다. 각 테스트는 종료 후 롤백된다.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CommonCodeMapperTest {

    @Autowired
    private CommonCodeMapper commonCodeMapper;

    @Test
    @DisplayName("목록: 기본 정렬은 코드그룹 코드, 건수와 감사 컬럼이 조회된다")
    void selectListDefaultSort() {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();

        List<CodeGroup> list = commonCodeMapper.selectCodeGroupList(condition);

        assertThat(commonCodeMapper.countCodeGroupList(condition)).isEqualTo(9);
        assertThat(list).extracting(CodeGroup::getCodeGrpCode)
                .containsExactly("AUTH_TYPE", "DUTY_CODE", "FILE_EXT", "JOB_CODE", "JOB_GRP_CODE",
                        "POSI_CODE", "SEND_TYPE", "USER_STATUS", "USE_YN");
        assertThat(list.get(0).getCreatedAt()).isNotNull();
        assertThat(list.get(0).getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("목록: 페이징(LIMIT/OFFSET)이 적용된다")
    void selectListPaging() {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        condition.setSort(CodeGroupSortType.CODE_GRP_CODE);
        condition.setSize(2);
        condition.setPage(2);

        assertThat(commonCodeMapper.selectCodeGroupList(condition))
                .extracting(CodeGroup::getCodeGrpCode).containsExactly("FILE_EXT", "JOB_CODE");
    }

    @Test
    @DisplayName("목록: 키워드 부분 일치·사용여부 조건")
    void selectListByKeyword() {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        condition.setKeyword("사용자");
        condition.setUseYn("Y");

        assertThat(commonCodeMapper.selectCodeGroupList(condition))
                .extracting(CodeGroup::getCodeGrpCode).containsExactly("USER_STATUS");
    }

    @Test
    @DisplayName("목록: SQL 구문이 포함된 키워드도 값으로만 바인딩된다")
    void keywordIsBoundAsValue() {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        condition.setKeyword("' OR '1'='1");

        assertThat(commonCodeMapper.countCodeGroupList(condition)).isZero();
    }

    @Test
    @DisplayName("등록(PK 자동 발급) → 수정(updated_at 갱신) → 삭제")
    void insertUpdateDelete() {
        CodeGroup codeGroup = new CodeGroup();
        codeGroup.setCodeGrpCode("TEST_GRP");
        codeGroup.setCodeGrpNm("테스트");
        codeGroup.setUseYn("Y");
        codeGroup.markCreatedBy("tester");

        assertThat(commonCodeMapper.insertCodeGroup(codeGroup)).isEqualTo(1);
        Long id = codeGroup.getCodeGrpId();
        // DDL 테이블 옵션 AUTO_INCREMENT=1000 → 새로 발급하는 코드그룹 PK 는 1000 부터 (예제 데이터 PK 1~9 와 겹치지 않음)
        assertThat(id).isGreaterThanOrEqualTo(1000L);
        assertThat(commonCodeMapper.countCodeGroupByCode("TEST_GRP")).isEqualTo(1);
        assertThat(commonCodeMapper.selectCodeGroup(id)).isPresent();

        codeGroup.setCodeGrpNm("테스트-수정");
        codeGroup.markUpdatedBy("editor");
        assertThat(commonCodeMapper.updateCodeGroup(codeGroup)).isEqualTo(1);

        CodeGroup saved = commonCodeMapper.selectCodeGroup(id).orElseThrow();
        assertThat(saved.getCodeGrpNm()).isEqualTo("테스트-수정");
        assertThat(saved.getCodeGrpDesc()).isNull();
        assertThat(saved.getCreatedBy()).isEqualTo("tester");
        assertThat(saved.getUpdatedBy()).isEqualTo("editor");
        assertThat(saved.getUpdatedAt()).isAfterOrEqualTo(saved.getCreatedAt());

        assertThat(commonCodeMapper.deleteCodeGroup(id)).isEqualTo(1);
        assertThat(commonCodeMapper.selectCodeGroup(id)).isEmpty();
    }

    @Test
    @DisplayName("상세 코드 목록은 sort_ordr 순서, 건수는 삭제 가능 여부 판단에 사용")
    void selectCodes() {
        Long userStatId = findIdByCode("USER_STATUS");

        assertThat(commonCodeMapper.selectCodeList(userStatId))
                .extracting(Code::getCodeVal).containsExactly("ACTIVE", "LOCKED", "DORMANT");
        assertThat(commonCodeMapper.countCodeByGroup(userStatId)).isEqualTo(3);
        assertThat(commonCodeMapper.countCodeByGroup(findIdByCode("FILE_EXT"))).isZero();
    }

    private Long findIdByCode(String codeGrpCode) {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        condition.setKeyword(codeGrpCode);
        return commonCodeMapper.selectCodeGroupList(condition).stream()
                .filter(group -> group.getCodeGrpCode().equals(codeGrpCode))
                .findFirst().orElseThrow()
                .getCodeGrpId();
    }
}
