package com.ruda.wcp.module.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.dashboard.mapper.DashboardMapper;
import com.ruda.wcp.module.dashboard.service.DashboardService;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

/** 권한 확인 전 집계 금지 및 한국 오늘 범위의 단일 계산을 검증한다. */
class DashboardServiceTest {

    private final CurrentUserProvider currentUser = mock(CurrentUserProvider.class);
    private final AuthMapper auth = mock(AuthMapper.class);
    private final DashboardMapper mapper = mock(DashboardMapper.class);
    private final DashboardService service = new DashboardService(currentUser, auth, mapper);

    @Test
    void unauthenticatedAndForbiddenCallsNeverReadAggregateData() {
        when(currentUser.getLoginId()).thenThrow(new BusinessException(CommonErrorCode.UNAUTHORIZED));
        assertThatThrownBy(service::getAdminSummary).isInstanceOf(BusinessException.class);
        assertThatThrownBy(service::getDeveloperSummary).isInstanceOf(BusinessException.class);
        verifyNoInteractions(auth, mapper);
        reset(currentUser);
        when(currentUser.getLoginId()).thenReturn("operator");
        when(auth.selectActiveRoleCodes("operator")).thenReturn(List.of("GENERAL"));
        assertThatThrownBy(service::getAdminSummary).isInstanceOf(BusinessException.class);
        assertThatThrownBy(service::getDeveloperSummary).isInstanceOf(BusinessException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    void computesOneSeoulCalendarDayAndReloadsRolesForEveryRequest() {
        LocalDate today = LocalDate.of(2026, 12, 31);
        when(currentUser.getLoginId()).thenReturn("admin");
        when(auth.selectActiveRoleCodes("admin")).thenReturn(List.of("SYS_ADMIN"), List.of("GENERAL"));
        when(mapper.selectAdminSummary(today.atStartOfDay(), today.plusDays(1).atStartOfDay()))
                .thenReturn(new CamelHashMap().set("totalUsers", 7L).set("activeUsers", 4L).set("lockedUsers", 2L).set("todayUniqueUsers", 3L));
        try (var dates = mockStatic(DateTimeUtils.class, CALLS_REAL_METHODS)) {
            dates.when(DateTimeUtils::today).thenReturn(today);
            assertThat(service.getAdminSummary().todayUniqueUsers()).isEqualTo(3);
            assertThatThrownBy(service::getAdminSummary).isInstanceOf(BusinessException.class);
            dates.verify(DateTimeUtils::today, times(1));
        }
        verify(auth, times(2)).selectActiveRoleCodes("admin");
        verify(mapper).selectAdminSummary(today.atStartOfDay(), LocalDate.of(2027, 1, 1).atStartOfDay());
        verifyNoMoreInteractions(mapper);
    }
}
