package com.ruda.wcp.module.devportal.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Detail;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Row;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Run;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Spec;
import com.ruda.wcp.module.devportal.catalog.mapper.InterfaceSpecMapper;
import com.ruda.wcp.module.devportal.doc.dto.DevDocResponse;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.doc.service.DevDocService;
import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import lombok.RequiredArgsConstructor;

/** 연계 명세 문서의 코드와 연계 이력의 작업 코드를 연결한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InterfaceSpecService {
    private static final String TYPE = "IF";
    private final DevDocService documents;
    private final InterfaceSpecMapper mapper;
    private final DevEnvironment environment;

    public DevPage<Row> list(DevDocSearchRequest query, String env) {
        String current = environment.requireCurrent(env);
        query.setType(TYPE);
        var page = documents.getDocs(query);
        return new DevPage<>(page.content().stream().map(document -> row(document, current)).toList(), page.totalCount());
    }

    public Detail detail(Long id) {
        DevDocResponse document = documents.getTypedDocument(id, TYPE);
        return new Detail(row(document, environment.requireCurrent(null)),
                new Spec(document.summary(), document.content(), document.sourcePath()));
    }

    public List<Run> runs(Long id, int size) {
        DevDocResponse document = documents.getTypedDocument(id, TYPE);
        environment.requireCurrent(null);
        return mapper.recentRuns(document.code(), size).stream()
                .map(row -> new Run(row.getLong("runId"), row.getString("direction"), row.getString("statusCode"),
                        row.getLocalDateTime("createdAt").atZone(DateTimeUtils.ZONE_SEOUL).toInstant(),
                        row.getString("traceId"), row.getString("errorCode"))).toList();
    }

    private Row row(DevDocResponse document, String env) {
        return new Row(document.id(), document.code(), document.title(), env, "Y");
    }
}
