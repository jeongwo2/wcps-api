package com.ruda.wcp.module.devportal.standard;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.devportal.catalog.service.DbCatalogService;
import com.ruda.wcp.module.devportal.standard.mapper.StandardMapper;
import com.ruda.wcp.module.devportal.standard.service.StandardService;
import com.ruda.wcp.module.devportal.support.DeveloperChecker;
import com.ruda.wcp.module.devportal.work.mapper.DevWorkMapper;
import com.ruda.wcp.shared.auth.UserIdResolver;

class StandardTermWordsTest {
    @Test
    void returnsMappedWordsInMapperOrderAndChecksDeveloper() {
        var mapper = mock(StandardMapper.class);
        var checker = mock(DeveloperChecker.class);
        var service = new StandardService(mapper, mock(UserIdResolver.class), mock(DevWorkMapper.class), checker, mock(DbCatalogService.class));
        when(mapper.selectTerm(1L)).thenReturn(new CamelHashMap());
        when(mapper.selectTermWords(1L)).thenReturn(List.of(new CamelHashMap().set("wordId", 3L).set("wordName", "사용자"), new CamelHashMap().set("wordId", 4L).set("wordName", "명")));
        assertEquals(List.of("사용자", "명"), service.getTermWords(1L).stream().map(w -> w.name()).toList());
        verify(checker).requireDeveloper();
    }

    @Test
    void rejectsMissingTerm() {
        var mapper = mock(StandardMapper.class);
        var service = new StandardService(mapper, mock(UserIdResolver.class), mock(DevWorkMapper.class), mock(DeveloperChecker.class), mock(DbCatalogService.class));
        assertThrows(BusinessException.class, () -> service.getTermWords(42L));
        verify(mapper, never()).selectTermWords(anyLong());
    }
}
