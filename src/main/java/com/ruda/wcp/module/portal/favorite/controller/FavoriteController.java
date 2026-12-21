package com.ruda.wcp.module.portal.favorite.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.favorite.service.FavoriteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.favorite.controller.FavoriteController
 * 프로그램 목적: 즐겨찾기 메뉴 조회·저장 REST API(/api/portal/favorites) 요청을 FavoriteService 로 전달한다.
 *  - 사용처    : 포털 홈 즐겨찾기, 사이드바 즐겨찾기 편집
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "즐겨찾기(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/favorites")
@Validated // 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * 메소드명 : list
     * 하는 일  : GET /api/portal/favorites 요청을 받아 favoriteService.list 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<PortalDtos.Favorite>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/favorites 호출
     * </pre>
     */
    @Operation(summary = "내 즐겨찾기 목록")
    @GetMapping
    public CommonResponse<List<PortalDtos.Favorite>> list() {
        log.info("[Controller] FavoriteController.list request");
        return CommonResponse.ok(favoriteService.list());
    }

    /**
     * 메소드명 : replace
     * 하는 일  : PUT /api/portal/favorites 요청을 받아 favoriteService.replace 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - List<PortalDtos.Favorite>
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/portal/favorites 호출
     * </pre>
     */
    @Operation(summary = "즐겨찾기 전체 교체(순서 = 배열 순서, 최대 10개)")
    @PutMapping
    public CommonResponse<List<PortalDtos.Favorite>> replace(@Valid @RequestBody PortalDtos.FavoriteSaveRequest request) {
        log.info("[Controller] FavoriteController.replace request");
        return CommonResponse.ok(favoriteService.replace(request));
    }
}

/* ============================================================================
 * [코드 리뷰] 즐겨찾기 컨트롤러. 데이터 흐름: 요청 → 검증 → FavoriteService → CommonResponse. 사용자 식별은 Service 가 로그인 정보로 한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) PUT: 자원 전체를 새 값으로 교체하는 요청. 같은 요청을 여러 번 보내도 결과가 같다(멱등).
 * 2) 요청 본문에 userId 를 받지 않는다: 사용자는 서버가 로그인 정보로 정하므로 남의 즐겨찾기를 바꿀 수 없다.
 * ============================================================================
 */
