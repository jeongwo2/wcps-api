package com.ruda.wcp.module.portal.favorite.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.module.portal.PortalErrorCode;
import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.favorite.mapper.FavoriteMapper;
import com.ruda.wcp.module.auth.service.AuthService;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.favorite.service.FavoriteService
 * 프로그램 목적: 사용자 즐겨찾기 메뉴(포털 홈 바로가기)를 조회하고 전체 교체 방식으로 저장한다.
 *  - 업무 설명: 최대 PortalConstants.FAVORITE_MAX 개. 요청 순서가 표시 순서가 된다. 사용 중이고 화면 URL 이 있는 WCP 메뉴만 허용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 내 즐겨찾기 조회  2) 즐겨찾기 전체 교체
 * 코딩 순서 : ① 로그인 사용자 → ② 중복 제거·개수·메뉴 유효성 검증 → ③ 삭제 후 재등록
 *  - 책임      : 즐겨찾기 업무 규칙 (SQL 은 FavoriteMapper)
 *  - 변경 영향 : /api/portal/favorites, tb_user_favorite
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 즐겨찾기 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class FavoriteService {

    private final FavoriteMapper mapper;
    private final LoginUserResolver userResolver;
    private final AuthService authService;

    /**
     * 메소드명 : list
     * 하는 일  : 내 즐겨찾기 메뉴 목록을 저장 순서대로 반환한다.
     * <pre>[사용처] FavoriteController.list, PortalHomeService.getHome</pre>
     */
    public List<PortalDtos.Favorite> list() {
        Set<Long> permitted = accessibleMenuIds();
        return mapper.selectFavorites(userResolver.requireUserId()).stream()
                .map(PortalDtos.Favorite::from).filter(item -> permitted.contains(item.menuId())).toList();
    }

    /**
     * 메소드명 : replace
     * 하는 일  : 즐겨찾기를 요청 목록으로 전부 교체한다. 빈 목록이면 모두 해제한다.
     * @throws BusinessException PTL_001 사용할 수 없는 메뉴 포함 또는 개수 초과
     * <pre>[사용처] FavoriteController.replace</pre>
     */
    @Transactional
    public List<PortalDtos.Favorite> replace(PortalDtos.FavoriteSaveRequest request) {
        Long userId = userResolver.requireUserId();
        // ListUtils.distinctBy는 첫 등장 순서를 유지해 요청 배열의 표시 순서가 그대로 저장된다.
        List<Long> menuIds = ListUtils.distinctBy(request.menuIds(), id -> id);
        if (menuIds.size() > PortalConstants.FAVORITE_MAX
                || !accessibleMenuIds().containsAll(menuIds)
                || (!menuIds.isEmpty() && mapper.countAvailableMenus(menuIds) != menuIds.size())) {
            throw new BusinessException(PortalErrorCode.FAVORITE_MENU_INVALID);
        }
        String loginId = userResolver.loginId();
        mapper.deleteAll(userId);
        for (int i = 0; i < menuIds.size(); i++) {
            mapper.insert(userId, menuIds.get(i), i + 1, loginId);
        }
        return list();
    }

    /** 로그인 프로필과 동일한 서버 메뉴 권한으로 즐겨찾기 읽기·저장을 제한한다. */
    private Set<Long> accessibleMenuIds() {
        return authService.currentProfile(userResolver.loginId()).menuItems().stream()
                .map(item -> item.menuId()).collect(Collectors.toSet());
    }
}

/* ============================================================================
 * [코드 리뷰] 즐겨찾기 서비스. 데이터 흐름: 요청 menuIds → 중복 제거·검증 → 본인 행 삭제 → 순서대로 INSERT → 목록 반환.
 * - 메뉴 유효성은 사용 여부·URL·시스템 소속으로 판단한다. 사용자별 메뉴 권한 검사는 이 서비스에 없다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 전체 교체(replace): 부분 추가·삭제 API 대신 "최종 목록"을 통째로 받아 순서 문제와 중복을 한 번에 해결한다.
 * 2) 기본 readOnly 트랜잭션: 클래스에 readOnly=true 를 두고 쓰기 메서드에만 @Transactional 을 다시 붙여 실수로 쓰기를 막는다.
 * ============================================================================
 */
