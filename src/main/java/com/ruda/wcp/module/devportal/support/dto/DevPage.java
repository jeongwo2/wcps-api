package com.ruda.wcp.module.devportal.support.dto;

import java.util.List;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;

/** 개발자 화면 설계서의 목록 응답 형식이다. */
public record DevPage<T>(List<T> list, long total) {
    public static <T> DevPage<T> from(PageResponse<T> page) {
        return new DevPage<>(page.content(), page.totalCount());
    }

    public static <T> DevPage<T> slice(List<T> rows, PageCondition condition) {
        int start = (int) Math.min(condition.getOffset(), rows.size());
        int end = Math.min(start + condition.getSize(), rows.size());
        return new DevPage<>(List.copyOf(rows.subList(start, end)), rows.size());
    }
}
