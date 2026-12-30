package com.ruda.wcp.module.portal.home.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.HomePreference;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.HomeWidget;
import com.ruda.wcp.module.portal.home.mapper.PortalMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.home.service.HomePreferenceService
 * 프로그램 목적: 홈 화면 개인 설정(위젯 순서·숨김, 통화, 날씨 사업장)을 tb_user.pref_json 의 "home" 키에 저장한다.
 *  - [주의] pref_json 은 다른 설정도 함께 쓰는 컬럼이므로 "home" 키만 바꾸고 나머지는 그대로 둔다.
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용
public class HomePreferenceService {

    private static final String HOME_KEY = "home";

    private final PortalMapper mapper;
    private final LoginUserResolver userResolver;

    /** 내 홈 설정. 저장한 적이 없으면 모든 항목이 null. */
    public HomePreference get() {
        return toPreference(readAll(userResolver.requireUserId()).get(HOME_KEY));
    }

    /**
     * 메소드명 : save
     * 하는 일  : 요청에 값이 있는 항목만 바꿔 저장한다.
     * @param request 바꿀 항목
     * @return 저장된 홈 설정
     * @throws BusinessException COM_400 출퇴근 위젯을 숨기려 한 경우
     * <pre>[사용처] PortalHomeController.savePreferences</pre>
     */
    @Transactional
    public HomePreference save(HomePreference request) {
        if (request.hiddenWidgets() != null && request.hiddenWidgets().contains(HomeWidget.ATTENDANCE)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Long userId = userResolver.requireUserId();
        Map<String, Object> all = readAll(userId);
        HomePreference old = toPreference(all.get(HOME_KEY));
        HomePreference merged = new HomePreference(
                pick(request.widgets(), old.widgets()), pick(request.hiddenWidgets(), old.hiddenWidgets()),
                pick(request.currencies(), old.currencies()),
                request.weatherSite() == null ? old.weatherSite() : request.weatherSite());
        all.put(HOME_KEY, merged);
        mapper.updatePreference(userId, JsonUtils.toJson(all), userResolver.loginId());
        return merged;
    }

    private Map<String, Object> readAll(Long userId) {
        String json = mapper.selectPreference(userId);
        return json == null || json.isBlank() ? new LinkedHashMap<>() : new LinkedHashMap<>(JsonUtils.toMap(json));
    }

    private HomePreference toPreference(Object value) {
        return value == null ? new HomePreference(null, null, null, null) : JsonUtils.convert(value, HomePreference.class);
    }

    private <T> List<T> pick(List<T> requested, List<T> saved) {
        return requested == null ? saved : requested.stream().distinct().toList();
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: 요청 → 기존 JSON 읽기 → "home" 키 병합 → 저장.
 *
 * [초보자 핵심 개념] 1) PATCH: 보낸 항목만 바꾸는 수정. 2) @Transactional: 읽고 저장하는 과정을 한 묶음으로 처리한다.
 * ============================================================================
 */
