package com.ruda.wcp.global.security;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.AdministratorChecker
 * 프로그램 목적: 로그인 사용자가 최고관리자(SYS_ADMIN)인지 확인하는 공통 창구.
 *               권한그룹 관리·사용자 관리처럼 최고관리자 전용 업무가 같은 규칙을 반복 구현하지 않게 한다.
 *  - 업무 설명: 사용 중인 계정 + 사용 중인 SYS_ADMIN 권한그룹 할당이 있어야 관리자로 본다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 관리자 확인 후 로그인 ID 반환(아니면 403)  2) 특정 로그인 ID 의 관리자 여부 확인
 * 코딩 순서 : ① CurrentUserProvider 로 로그인 ID 조회 → ② AdminAccessMapper 로 할당 건수 확인 → ③ 0 건이면 COM_403
 *  - 책임      : 최고관리자 여부 판단 단일 창구 (권한 판단 규칙은 여기에만 둔다)
 *  - 허용 의존 : global(exception), global.security(CurrentUserProvider·AdminAccessMapper), global.code(PlatformCodes 경유 SQL) / module 참조 금지
 *  - 변경 영향 : 관리 API 를 가진 업무 Service 약 25개의 인가 (권한·메뉴·프로그램·사용자·조직·직급·휴직·마스터·콘텐츠·운영 Service)
 *  - 사용 방식 : Service 메서드 첫 줄에서 requireAdministrator() 호출 → 통과하면 받은 로그인 ID 를 감사 컬럼에 사용
 *  - SQL        : AdminAccessMapper.countAdminAssignments (resources/mapper/global/security/AdminAccessMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    RoleService.requireAdministrator 를 공통 모듈로 이동 (사용자 관리에서도 사용)
 * 2026.11.12  WCPS    DDL 반영: 최고관리자 코드 SYS_ADMIN
 * ============================================================================
 */
@Component // 공통 Bean 등록 → 업무 Service 가 생성자 주입으로 사용
@RequiredArgsConstructor // final 필드 생성자 자동 생성
public class AdministratorChecker {

    private final CurrentUserProvider currentUserProvider;
    private final AdminAccessMapper adminAccessMapper;

    /**
     * 메소드명 : requireAdministrator
     * 하는 일  : 로그인 사용자가 최고관리자인지 확인하고, 감사 컬럼용 로그인 ID 를 돌려준다
     * @return 로그인 ID
     * @throws BusinessException COM_401 미인증, COM_403 최고관리자 아님
     * <pre>
     *  [사용처] RoleService, MenuService, UserService, DepartmentService, UserGroupService 등 관리 업무 Service 25개
     * </pre>
     */
    // TODO:[개선안] 인가 규칙은 메뉴 권한 체계 완성 후 Spring Security(@PreAuthorize 등)로 옮긴다 (승인 필요)
    public String requireAdministrator() {
        String loginId = currentUserProvider.getLoginId();
        if (!isAdministrator(loginId)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return loginId;
    }

    /**
     * 메소드명 : isAdministrator
     * 하는 일  : 지정한 로그인 ID 가 현재 최고관리자 권한을 갖는지 확인 (같은 트랜잭션의 변경 결과도 반영된다)
     * @param loginId 로그인 ID
     * @return 관리자면 true
     * <pre>
     *  [사용처] requireAdministrator, UserService 사용자 수정 (본인 잠금 방지: 변경 후에도 관리자인지 재확인)
     * </pre>
     */
    public boolean isAdministrator(String loginId) {
        return adminAccessMapper.countAdminAssignments(loginId) > 0;
    }
}

/* ============================================================================
 * [코드 리뷰] 관리자 확인 공통 모듈. 데이터 흐름: Service → requireAdministrator → CurrentUserProvider·AdminAccessMapper → 로그인 ID 또는 403.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 공통화 기준 : 같은 규칙이 2곳 이상에서 필요해지면 공통 모듈로 옮긴다. 규칙이 바뀔 때 한 곳만 고치면 된다.
 * 2) 서버 인가 : 화면에서 버튼을 숨겨도 API 는 직접 호출할 수 있다. 권한 검사는 반드시 서버에서 한다.
 * ============================================================================
 */
