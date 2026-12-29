package com.ruda.wcp.module.platform.approval.controller;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.platform.approval.service.MyLineService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 개인 결재선 조회와 저장 API. */
@RestController
@RequestMapping("/api/portal/approvals/my-lines")
@RequiredArgsConstructor
public class MyLineController {
    private final MyLineService service;

    @GetMapping
    public CommonResponse<List<Map<String, Object>>> list(@RequestParam(name="form_id", required=false) Long formId) {
        return CommonResponse.ok(service.list(formId).stream().map(MyLineController::responseFields).toList());
    }

    @GetMapping("/{id}")
    public CommonResponse<Map<String, Object>> detail(@PathVariable long id) {
        var response = responseFields(service.detail(id));
        response.put("my_line_id", id);
        return CommonResponse.ok(response);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<Map<String, Long>> create(@Valid @RequestBody SaveRequest request) {
        return CommonResponse.ok(saved(service.save(null, null, request.lineName(), request.formId(),
                request.defaultYn(), toItems(request.items()))));
    }

    @PutMapping("/{id}")
    public CommonResponse<Map<String, Long>> update(@PathVariable long id, @Valid @RequestBody SaveRequest request) {
        return CommonResponse.ok(saved(service.save(id, request.version(), request.lineName(), request.formId(),
                request.defaultYn(), toItems(request.items()))));
    }

    @DeleteMapping("/{id}")
    public CommonResponse<Map<String, Long>> delete(@PathVariable long id, @RequestParam long version) {
        service.delete(id, version);
        return CommonResponse.ok(Map.of("id", id));
    }

    @PatchMapping("/order")
    public CommonResponse<Map<String, Integer>> reorder(@Valid @RequestBody OrderRequest request) {
        return CommonResponse.ok(Map.of("count", service.reorder(request.items().stream()
                .map(item -> new MyLineService.OrderItem(item.id(), item.version())).toList())));
    }

    /** 설계서 필드명과 기존 자바 필드명을 모두 받는다. */
    public record SaveRequest(@JsonAlias("line_nm") @NotBlank @Size(max=50) String lineName,
            @JsonAlias("form_id") Long formId, @JsonAlias("default_yn") @NotNull String defaultYn,
            @NotEmpty @Size(max = 40) List<@NotNull @Valid ItemRequest> items, Long version) { }
    public record ItemRequest(@JsonAlias("user_id") @NotNull Long userId,
            @JsonAlias("appr_type_code") @NotBlank String type) { }
    public record OrderRequest(@NotEmpty @Size(max = 20) List<@NotNull @Valid OrderItemRequest> items) { }
    public record OrderItemRequest(@NotNull Long id, @NotNull Long version) { }

    private static List<MyLineService.Item> toItems(List<ItemRequest> items) {
        return items.stream().map(item -> new MyLineService.Item(item.userId(), item.type())).toList();
    }

    private static Map<String, Long> saved(CamelHashMap row) {
        return Map.of("id", row.getLong("id"), "version", row.getLong("version"));
    }

    /** MyBatis의 자바 키를 화면 설계서의 JSON 필드명으로 돌려준다. */
    private static Map<String, Object> responseFields(CamelHashMap row) {
        var fields = new LinkedHashMap<String, Object>();
        row.forEach((name, value) -> {
            if ("items".equals(name) && value instanceof List<?> items) {
                fields.put(name, items.stream().map(CamelHashMap.class::cast)
                        .map(MyLineController::responseFields).toList());
            } else {
                fields.put(StringUtils.camelToSnake(name), value);
            }
        });
        return fields;
    }
}
