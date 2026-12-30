package com.ruda.wcp.module.devportal.support.service;

import com.ruda.wcp.module.devportal.support.mapper.DeveloperAccessMapper;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.code.PlatformCodes;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.support.service.DeveloperChecker
 * 프로그램 목적: 개발자 포털(/api/dev/**) 접근 권한을 서버에서 확인한다.
 *  - 업무 설명: 개발자(DEVELOPER) 또는 최고관리자(SYS_ADMIN) 역할이 유효하게 부여된 사용자만 접근할 수 있다.
 *               메뉴가 보이는지와 무관하게 API 마다 이 검사를 한다(화면 숨김만으로는 접근을 막지 못한다).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) requireDeveloper: 접근 가능하면 로그인 ID 반환, 아니면 403
 *             2) requireStandardReviewer: 표준 담당자·최고관리자만 통과(표준 신청 검토)
 * 코딩 순서 : ① 로그인 ID 확인(미인증 401) → ② 역할 할당 건수 조회 → ③ 0 건이면 403
 *  - 책임      : 개발자 포털 접근 판단의 단일 위치
 *  - 허용 의존 : global, shared(auth·code) / 다른 업무 module 참조 금지
 *  - 사용처    : DevDocService, DevWorkService, StandardService, DbCatalogService, ApiCatalogService
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Component // 개발자 포털 공통 Bean → 각 업무 Service 가 생성자 주입으로 사용
@RequiredArgsConstructor // final 필드 생성자 주입
public class DeveloperChecker {

    /** 개발자 권한그룹 코드 (tb_author_grp.author_grp_code). */
    public static final String DEVELOPER_ROLE = "DEVELOPER";

    /** 데이터 표준 담당자 권한그룹 코드 (표준 신청 검토 담당). */
    public static final String STANDARD_STEWARD_ROLE = "STD_STEWARD";

    private final CurrentUserProvider currentUserProvider;
    private final DeveloperAccessMapper mapper;

    /** 인증 프로필과 동일한 유효 메뉴 권한을 API 진입 시 검사한다. */
    public void requireMenu(String loginId, String menuCode) {
        if (!availableMenus(loginId).contains(menuCode)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }

    public Set<String> availableMenus(String loginId) {
        return Set.copyOf(mapper.selectGrantedMenus(loginId));
    }

    public String requireDeveloper(String menuCode) {
        String loginId = requireDeveloper();
        requireMenu(loginId, menuCode);
        return loginId;
    }

    /**
     * 메소드명 : requireDeveloper
     * 하는 일  : 로그인 사용자가 개발자 또는 최고관리자인지 확인하고 로그인 ID 를 돌려준다.
     * @return 로그인 ID
     * @throws BusinessException COM_401 미인증, COM_403 역할 없음
     */
    public String requireDeveloper() {
        String loginId = currentUserProvider.getLoginId();
        if (mapper.countRoleAssignments(loginId, List.of(DEVELOPER_ROLE, PlatformCodes.ADMIN_AUTHOR_GRP_CODE)) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return loginId;
    }

    /**
     * 메소드명 : requireStandardReviewer
     * 하는 일  : 로그인 사용자가 데이터 표준 담당자(STD_STEWARD) 또는 최고관리자인지 확인하고 로그인 ID 를 돌려준다.
     *            개발자(DEVELOPER)만으로는 표준 신청을 검토할 수 없다(신청자와 검토자 분리).
     * @return 로그인 ID
     * @throws BusinessException COM_401 미인증, COM_403 역할 없음
     */
    /** 지정한 로그인 ID 가 데이터 표준 담당자(STD_STEWARD) 또는 최고관리자인지 확인한다(담당자 지정 대상 검증용). */
    public boolean isStandardReviewer(String loginId) {
        return mapper.countRoleAssignments(loginId, List.of(STANDARD_STEWARD_ROLE, PlatformCodes.ADMIN_AUTHOR_GRP_CODE)) > 0;
    }

    /** 지정한 로그인 ID 가 최고관리자인지 확인한다(담당자가 아니어도 모든 신청을 검토할 수 있는지 판단). */
    public boolean isAdministrator(String loginId) {
        return mapper.countRoleAssignments(loginId, List.of(PlatformCodes.ADMIN_AUTHOR_GRP_CODE)) > 0;
    }

    public String requireStandardReviewer() {
        String loginId = currentUserProvider.getLoginId();
        if (mapper.countRoleAssignments(loginId, List.of(STANDARD_STEWARD_ROLE, PlatformCodes.ADMIN_AUTHOR_GRP_CODE)) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return loginId;
    }
}

/* ============================================================================
 * [코드 리뷰] 개발자 포털 인가 모듈. 데이터 흐름: Service → requireDeveloper → DeveloperAccessMapper → 로그인 ID 또는 403.
 * - 보안 관련: 서버 인가(IDOR·권한 상승 방지) → SonarQube·ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 서버 인가: 메뉴를 숨겨도 API 는 직접 호출할 수 있으므로 모든 API 첫 줄에서 역할을 확인한다.
 * 2) 공통화: 같은 검사를 여러 Service 가 반복하지 않도록 한 클래스에 모아 규칙이 바뀌면 한 곳만 고친다.
 * ============================================================================
 */
