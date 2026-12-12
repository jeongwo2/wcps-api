package com.ruda.wcp.module.operation.batch;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.module.auth.service.AccountRequestService;
import com.ruda.wcp.module.operation.batch.mapper.BatchJobMapper;
import com.ruda.wcp.module.operation.batch.model.BatchJob;
import com.ruda.wcp.module.operation.batch.service.BatchJobService;
import com.ruda.wcp.module.operation.batch.service.HolidaySyncService;
import com.ruda.wcp.shared.auth.AdministratorChecker;

class BatchJobExecutionTest {
    @Test
    void executesSupportedJobAndRecordsCompletion() {
        BatchJobMapper mapper = mock(BatchJobMapper.class);
        AdministratorChecker admin = mock(AdministratorChecker.class);
        AccountRequestService requests = mock(AccountRequestService.class);
        PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenAnswer(invocation -> new SimpleTransactionStatus());
        when(admin.requireAdministrator()).thenReturn("admin");
        BatchJob job = new BatchJob();
        job.setJobId(1L); job.setJobName("ACCOUNT_REQUEST_PURGE"); job.setUseYn("Y");
        when(mapper.selectJob(1L)).thenReturn(Optional.of(job));
        when(mapper.claimRun(1L, "admin")).thenReturn(1);
        doAnswer(invocation -> { invocation.<Map<String, Object>>getArgument(0).put("runId", 7L); return 1; }).when(mapper).insertRun(anyMap());
        new BatchJobService(mapper, admin, requests, manager, mock(HolidaySyncService.class)).requestRun(1L);
        verify(requests).purgeExpiredRequests();
        verify(mapper).finishRun(eq(7L), eq("SUCCESS"), anyString());
        verify(mapper).finishJob(1L, "SUCCESS");
    }

    @Test
    void rejectsJobsWithoutAnImplementation() {
        BatchJobMapper mapper = mock(BatchJobMapper.class);
        AdministratorChecker admin = mock(AdministratorChecker.class);
        AccountRequestService requests = mock(AccountRequestService.class);
        BatchJob job = new BatchJob(); job.setJobName("UNIMPLEMENTED"); job.setUseYn("Y");
        when(mapper.selectJob(1L)).thenReturn(Optional.of(job));
        assertThrows(BusinessException.class, () -> new BatchJobService(mapper, admin, requests, mock(PlatformTransactionManager.class), mock(HolidaySyncService.class)).requestRun(1L));
        verifyNoInteractions(requests);
    }

    @Test
    void rejectsDeletionWhenJobIsStillActive() {
        BatchJobMapper mapper = mock(BatchJobMapper.class);
        AdministratorChecker admin = mock(AdministratorChecker.class);
        BatchJob job = new BatchJob(); job.setJobName("ACTIVE_JOB"); job.setUseYn("Y");
        when(mapper.selectJob(1L)).thenReturn(Optional.of(job));
        var service = new BatchJobService(mapper, admin, mock(AccountRequestService.class), mock(PlatformTransactionManager.class), mock(HolidaySyncService.class));
        assertThrows(BusinessException.class, () -> service.deleteJob(1L));
        verify(admin).requireAdministrator();
        verify(mapper).deleteJob(1L);
    }

    @Test
    void reportsRunningHistoryForAdministrator() {
        BatchJobMapper mapper = mock(BatchJobMapper.class);
        AdministratorChecker admin = mock(AdministratorChecker.class);
        BatchJob job = new BatchJob(); job.setJobId(1L);
        when(mapper.selectJob(1L)).thenReturn(Optional.of(job));
        when(mapper.countRunning(1L)).thenReturn(1);
        var service = new BatchJobService(mapper, admin, mock(AccountRequestService.class), mock(PlatformTransactionManager.class), mock(HolidaySyncService.class));
        assertTrue(service.isRunning(1L));
        verify(admin).requireAdministrator();
    }
}
