package com.ruda.wcp.module.adminportal.contentadmin.service;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.contentadmin.dto.ContentDtos;
import com.ruda.wcp.module.adminportal.contentadmin.mapper.BannerMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.service.BannerService
 * 프로그램 목적: 메인 홈의 배너·팝업을 관리자가 등록·수정·삭제하고, 사용자에게는 오늘 노출 중인 것만 보여 준다.
 *  - 업무 설명: 배너는 홈 상단(HOME_TOP)·본문(HOME_MAIN), 팝업은 중앙(POPUP_CENTER)에 노출한다. 노출 기간(시작일~종료일)과 표시 순서를 정하며
 *               이동 주소는 앱 내부 경로 또는 https 만 허용한다(javascript: 같은 주소로 스크립트가 실행되는 것을 막는다).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 관리 목록  2) 오늘 노출 중 조회(사용자)  3) 등록·수정·삭제(관리자)
 * 코딩 순서 : ① 권한 확인 → ② 이동 주소 검증 → ③ 저장 → ④ 응답 변환(active = 오늘 노출 여부)
 *  - 책임      : 배너·팝업 업무 규칙 (SQL 은 BannerMapper)
 *  - 허용 의존 : global, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class BannerService {

    /** 허용하는 이동 주소: 앱 내부 경로(/ 로 시작, // 와 역슬래시 제외) 또는 https 주소. */
    private static final Pattern ALLOWED_LINK = Pattern.compile("^(/(?!/)[^\\\\\\s]*|https://[^\\s]+)$");

    private final BannerMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : getAdminList
     * 하는 일  : 관리 목록(삭제 제외)을 유형별로 조회한다. 노출 여부(active)를 함께 돌려준다.
     * <pre>[사용처] AdminContentController.getBanners</pre>
     */
    public List<ContentDtos.Banner> getAdminList(String type) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        return mapper.selectAdminList(StringUtils.trimToNull(type)).stream().map(row -> ContentDtos.Banner.from(row, today)).toList();
    }

    /**
     * 메소드명 : getActive
     * 하는 일  : 오늘 노출 중인 배너·팝업을 위치·순서대로 조회한다. 로그인 사용자 누구나 조회할 수 있다.
     * <pre>[사용처] PortalContentController.getBanners</pre>
     */
    public List<ContentDtos.Banner> getActive(String position) {
        currentUserProvider.getLoginId();
        LocalDate today = DateTimeUtils.today();
        return mapper.selectActive(StringUtils.trimToNull(position), today).stream().map(row -> ContentDtos.Banner.from(row, today)).toList();
    }

    /**
     * 메소드명 : createBanner
     * 하는 일  : 배너·팝업을 등록한다(최고관리자).
     * @throws BusinessException ADP_012 이동 주소 형식 오류
     * <pre>[사용처] AdminContentController.createBanner</pre>
     */
    @Transactional
    public ContentDtos.Banner createBanner(ContentDtos.BannerSave request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap values = values(request, loginId);
        mapper.insert(values);
        return find(values.getLong("bannerId"));
    }

    /**
     * 메소드명 : updateBanner
     * 하는 일  : 배너·팝업을 수정한다(최고관리자).
     * @throws BusinessException ADP_007 없음, ADP_012 이동 주소 형식 오류
     * <pre>[사용처] AdminContentController.updateBanner</pre>
     */
    @Transactional
    public ContentDtos.Banner updateBanner(Long bannerId, ContentDtos.BannerSave request) {
        String loginId = administratorChecker.requireAdministrator();
        if (mapper.update(values(request, loginId).set("bannerId", bannerId)) == 0) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return find(bannerId);
    }

    /**
     * 메소드명 : deleteBanner
     * 하는 일  : 배너·팝업을 삭제(사용 안 함 처리)한다(최고관리자).
     * @throws BusinessException ADP_007 없음
     * <pre>[사용처] AdminContentController.deleteBanner</pre>
     */
    @Transactional
    public void deleteBanner(Long bannerId) {
        String loginId = administratorChecker.requireAdministrator();
        if (mapper.disable(bannerId, loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : find
     * 하는 일  : 배너 1건을 조회해 응답으로 변환한다(노출 상태는 오늘 날짜 기준). 없으면 예외를 던진다.
     * @param bannerId 배너 PK
     * @return 배너 응답
     * @throws BusinessException CONTENT_NOT_FOUND
     * <pre>
     *  [사용처] 배너 수정·삭제·상태 변경
     * </pre>
     */
    private ContentDtos.Banner find(Long bannerId) {
        CamelHashMap row = mapper.selectOne(bannerId);
        if (row == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return ContentDtos.Banner.from(row, DateTimeUtils.today());
    }

    /** 저장 값 구성. 이동 주소는 허용 형식인지 검사하고, 비어 있으면 null 로 저장한다. */
    private CamelHashMap values(ContentDtos.BannerSave request, String loginId) {
        String link = StringUtils.trimToNull(request.linkUrl());
        if (link != null && !ALLOWED_LINK.matcher(link).matches()) {
            throw new BusinessException(AdminPortalErrorCode.LINK_NOT_ALLOWED);
        }
        return new CamelHashMap().set("typeCode", request.type()).set("positionCode", request.position())
                .set("title", request.title().trim()).set("content", StringUtils.trimToNull(request.content()))
                .set("linkUrl", link).set("startDate", request.startDate()).set("endDate", request.endDate())
                .set("sortOrdr", request.sortOrder() == null ? 0 : request.sortOrder()).set("loginId", loginId);
    }
}

/* ============================================================================
 * [코드 리뷰] 배너·팝업 서비스. 데이터 흐름: 관리 = 최고관리자 확인 → 이동 주소 검증 → 저장 / 노출 = 로그인 확인 → 오늘 기간·사용 중만 조회.
 * - 보안 관련: 이동 주소 허용 목록 검증(javascript: 등 차단), 서버 인가 → SonarQube·ZAP 점검 대상. 화면도 href 에 넣기 전에 형식을 다시 확인한다.
 * - TODO:[개선안] 이미지 파일 연결(image_file_id)은 첨부파일 업로드 연계와 함께 구현한다. 현재는 제목·내용·이동 주소만 다룬다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 허용 목록(화이트리스트) 검증: "나쁜 것을 막는" 대신 "허용한 형식만 통과"시키면 새로운 우회 방법에도 안전하다.
 * 2) 노출 기간: 오늘이 시작일 이상·종료일 이하일 때만 보인다. 날짜 비교는 서버의 서울 시간(DateTimeUtils)으로 한다.
 * ============================================================================
 */
