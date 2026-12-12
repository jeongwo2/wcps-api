package com.ruda.wcp.global.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindException;
import org.springframework.validation.MapBindingResult;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.response.ErrorResponse;

import java.util.Map;

class GlobalErrorResponseTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void businessErrorKeepsExistingResponseFieldsAndTraceId() throws Exception {
        MDC.put(TraceIdFilter.MDC_KEY, "trace-test");
        var result = handler.handleBusiness(new BusinessException(CommonErrorCode.NOT_FOUND));
        assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
        var body = json.valueToTree(result.getBody());
        assertFalse(body.get("success").asBoolean());
        assertEquals(CommonErrorCode.NOT_FOUND.getCode(), body.get("code").asText());
        assertEquals("trace-test", body.get("traceId").asText());
        assertEquals(404, body.get("status").asInt());
        assertTrue(body.has("timestamp"));
        assertFalse(body.has("fieldErrors"));
    }

    @Test
    void validationErrorsNeverIncludeRejectedValues() {
        var binding = new MapBindingResult(Map.of("password", "private-value"), "request");
        binding.rejectValue("password", "invalid", "invalid password");
        var result = handler.handleBind(new BindException(binding));
        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        String serialized = json.valueToTree(result.getBody()).toString();
        assertTrue(serialized.contains("fieldErrors"));
        assertFalse(serialized.contains("private-value"));
        assertFalse(serialized.contains("rejectedValue"));
    }

    @Test
    void unexpectedErrorDoesNotExposeExceptionDetails() {
        var request = new MockHttpServletRequest();
        var error = new IllegalStateException("private backend detail");
        var result = handler.handleUnexpected(error, request);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, result.getStatusCode());
        assertSame(error, request.getAttribute(GlobalExceptionHandler.UNHANDLED_EXCEPTION_ATTRIBUTE));
        assertFalse(json.valueToTree(result.getBody()).toString().contains("private backend detail"));
    }

    @Test
    void blankCustomMessageFallsBackToErrorCodeMessage() {
        assertEquals(CommonErrorCode.INVALID_INPUT.getMessage(), ErrorResponse.of(CommonErrorCode.INVALID_INPUT, " ").message());
    }
}
