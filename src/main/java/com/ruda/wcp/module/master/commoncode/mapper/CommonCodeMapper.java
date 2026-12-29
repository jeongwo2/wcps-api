package com.ruda.wcp.module.master.commoncode.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.model.Code;
import com.ruda.wcp.module.master.commoncode.model.CodeGroup;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.mapper.CommonCodeMapper
 * 프로그램 목적: 공통코드 테이블(tb_cmmn_code_grp, tb_cmmn_code)에 SQL 을 실행하는 창구. SQL 본문은 XML 에 있다.
 *  - 업무 설명: SQL 위치 = resources/mapper/master/commoncode/CommonCodeMapper.xml
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 코드그룹 목록·건수·단건 조회  2) 코드그룹 등록·수정·삭제  3) 상세 코드 목록·건수 조회
 * 코딩 순서 : ① 메서드 선언 → ② XML 에 같은 id 의 SQL 작성 → ③ H2 Mapper 테스트로 SQL 확인
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * [연결 원리]
 * - 구현 클래스가 없어도 동작한다: MyBatis 가 실행 시점에 프록시(대리 구현체)를 만들어 Bean 으로 등록한다.
 * - XML namespace = 이 인터페이스의 전체 이름, XML 의 id = 메서드 이름 → 둘이 같아야 연결된다 (다르면 기동 시 오류).
 * - 파라미터: DTO 하나면 그 필드명(#{keyword}), 단일 값은 @Param 이름(#{codeGrpId})으로 SQL 에 바인딩된다.
 * - 반환: List = 여러 행, Optional/모델 = 1행, long/int = COUNT 결과 또는 변경된 행 수.
 */
@Mapper // MyBatis Mapper Bean 등록 (인터페이스 ↔ XML SQL 자동 연결)
public interface CommonCodeMapper {

    /** 코드그룹 목록 (검색·정렬·페이징). */
    List<CodeGroup> selectCodeGroupList(CodeGroupSearchRequest condition);

    /** 코드그룹 목록 전체 건수 (페이징 계산용, 목록과 같은 검색 조건). */
    long countCodeGroupList(CodeGroupSearchRequest condition);

    /** 코드그룹 단건. 없으면 Optional.empty() → Service 에서 404 처리. */
    Optional<CodeGroup> selectCodeGroup(@Param("codeGrpId") Long codeGrpId); // @Param: SQL 의 #{codeGrpId} 이름 지정

    /** 코드그룹 코드(업무 키) 중복 검사. 1 이상이면 중복. */
    int countCodeGroupByCode(@Param("codeGrpCode") String codeGrpCode);

    /** 등록. 실행 후 발급된 PK 가 codeGroup.codeGrpId 에 채워진다 (useGeneratedKeys). */
    int insertCodeGroup(CodeGroup codeGroup);

    /** 수정. 반환값 = 수정된 행 수 (0 이면 대상 없음). */
    int updateCodeGroup(CodeGroup codeGroup);

    /** 삭제. 반환값 = 삭제된 행 수. */
    int deleteCodeGroup(@Param("codeGrpId") Long codeGrpId);

    /** 그룹의 상세 코드 목록 (정렬 순서). */
    List<Code> selectCodeList(@Param("codeGrpId") Long codeGrpId);

    /** 그룹의 상세 코드 건수 (삭제 가능 여부 판단). */
    int countCodeByGroup(@Param("codeGrpId") Long codeGrpId);

    Optional<Code> selectCode(@Param("codeGrpId") Long codeGrpId, @Param("cmmnCodeId") Long cmmnCodeId);

    Optional<Code> lockCode(@Param("codeGrpId") Long codeGrpId, @Param("cmmnCodeId") Long cmmnCodeId);

    int countCodeByValue(@Param("codeGrpId") Long codeGrpId, @Param("codeVal") String codeVal,
            @Param("excludeCodeId") Long excludeCodeId); // excludeCodeId: 수정 시 자기 자신 제외(등록은 null)

    int insertCode(Code code);

    int updateCode(Code code);

    int deleteCodes(@Param("codeGrpId") Long codeGrpId, @Param("cmmnCodeIds") List<Long> cmmnCodeIds);

    int updateCodeSortOrder(@Param("codeGrpId") Long codeGrpId, @Param("cmmnCodeId") Long cmmnCodeId,
            @Param("sortOrdr") Integer sortOrdr, @Param("updatedBy") String updatedBy);
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 공통코드 SQL 9개의 Java 진입점.
 * - 데이터 흐름 : Service → Mapper(프록시) → XML SQL(#{} 바인딩) → DB → 결과를 모델(CodeGroup, Code)로 자동 매핑.
 * - 개선 포인트 : 상세 코드 등록·수정·삭제 SQL 추가 필요.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) #{} 바인딩 : 값을 SQL 문장에 이어 붙이지 않고 "?" 자리에 따로 전달한다(PreparedStatement). 그래서 SQL Injection 이 불가능하다.
 *    ${} 는 문자열을 그대로 붙이므로 이 프로젝트에서는 금지한다.
 * 2) Optional 반환 : 조회 결과가 없을 때 null 대신 빈 Optional 이 온다. 호출하는 쪽이 "없는 경우"를 반드시 처리하게 만든다.
 * ============================================================================
 */
