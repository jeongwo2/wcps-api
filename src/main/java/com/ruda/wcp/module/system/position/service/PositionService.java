package com.ruda.wcp.module.system.position.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.AvailabilityResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.position.PositionErrorCode;
import com.ruda.wcp.module.system.position.dto.request.*;
import com.ruda.wcp.module.system.position.dto.response.*;
import com.ruda.wcp.module.system.position.mapper.PositionMapper;
import com.ruda.wcp.module.system.position.model.Position;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 파일명: PositionService
 * 프로그램 목적: 공통코드 기반 인사 기준정보를 동일 트랜잭션에서 변경하고 사유·전후 이력을 보존한다.
 * 주요 기능: CRUD, 계층·중복·참조 검증, 버전 검사, 일괄 변경, 이력·엑셀.
 * 코딩 순서: 관리자 확인 → 그룹 잠금 → 업무 검증 → 코드/부가정보/매핑/이력 저장.
 * 변경이력: 2026.11.13 공통코드 연계 및 API 명세 적용.
 */
@Service // 인사 기준 업무 Bean
@Slf4j
@RequiredArgsConstructor // 생성자 주입
@Transactional(readOnly = true) // 조회 기본, 변경은 개별 쓰기 트랜잭션
public class PositionService {
    private final PositionMapper positionMapper;
    private final AdministratorChecker administratorChecker;

    /** 탭 건수는 목록 검색 조건과 무관하게 전체 유형을 집계한다. */
    public PositionSummaryResponse getTypeSummary() {
        administratorChecker.requireAdministrator();
        CamelHashMap counts = positionMapper.selectTypeSummary();
        return new PositionSummaryResponse(
                counts.getLong("rank", 0L), counts.getLong("duty", 0L),
                counts.getLong("job", 0L), counts.getLong("jobGrp", 0L));
    }

    /** [2 단계] 목록과 건수가 같은 검색 조건을 사용한다. 사용처: 목록 API. */
    public PageResponse<PositionResponse> searchPositions(PositionSearchRequest condition) {
        administratorChecker.requireAdministrator();
        LocalDate date = resolveBaseDate(condition);
        return PageResponse.of(responses(positionMapper.selectPositionPage(condition), date),
                positionMapper.countPositionPage(condition), condition);
    }

    /** [1 단계] 인사 범위의 공통코드만 상세로 제공한다. */
    public PositionResponse getPosition(Long id) {
        administratorChecker.requireAdministrator();
        return response(find(id), today());
    }

    /** [1 단계] 등록된 시스템을 선택 옵션으로 제공한다. */
    public List<PositionSystemResponse> getSystems() {
        administratorChecker.requireAdministrator();
        return positionMapper.selectSystems().stream().map(row ->
                new PositionSystemResponse(row.getString("sysCode"), row.getString("sysNm"))).toList();
    }

    /** [2 단계] 인사 공통코드 그룹 내 중복을 확인한다. */
    public AvailabilityResponse checkCode(PositionStandardType type, String code, Long excludeId) {
        administratorChecker.requireAdministrator();
        PositionSearchRequest search = new PositionSearchRequest();
        search.setStdType(type);
        search.setCode(code);
        search.setBaseDate(today());
        boolean available = positionMapper.selectPositionExportList(search).stream().noneMatch(row ->
                code.equals(row.getString("posCode")) && !Objects.equals(excludeId, row.getLong("positionId")));
        return new AvailabilityResponse(code, available);
    }

    /**
     * [3 단계] 등록: 그룹 행 잠금으로 같은 구분의 중복 등록·계층 변경을 직렬화한다.
     * @param request 등록 값
     * @return 저장 결과(버전 포함)
     * @throws BusinessException 중복·기간·상위·시스템 오류
     */
    @Transactional // 코드·부가정보·시스템·이력 모두 성공해야 커밋
    public PositionResponse createPosition(PositionCreateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        Position value = request.toModel();
        value.setCodeGrpId(lock(request.getStdType()));
        value.markCreatedBy(loginId);
        validate(value, request.getApplySysCodes());
        if (value.isDraft()) value.setUseYn(YesNo.N);
        positionMapper.insertPosition(value);
        positionMapper.insertMetadata(value);
        replaceSystems(value.getPositionId(), request.getApplySysCodes(), loginId);
        PositionResponse after = response(find(value.getPositionId()), today());
        history(null, after, value.isDraft() ? "DRAFT" : "CREATE", request.getChangeReason(), loginId);
        log.info("[직급·직책] 등록 완료: positionId={}, stdType={}, draft={}", after.positionId(), after.stdTypeCode(), value.isDraft());
        return after;
    }

    /** [3 단계] 수정: 업무 키 변경은 사용자 참조가 없을 때만 허용하고 버전을 확인한다. */
    @Transactional // 충돌 시 앞선 공통코드 변경도 롤백
    public PositionResponse updatePosition(Long id, PositionUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap current = find(id);
        lock(PositionStandardType.valueOf(current.getString("stdTypeCode")));
        PositionResponse before = response(find(id), today());
        Position value = request.toModel(id);
        value.setStdTypeCode(before.stdTypeCode());
        value.setCodeGrpId(current.getLong("codeGrpId"));
        value.setPosCode(request.getPosCode() == null ? before.posCode() : request.getPosCode());
        value.markUpdatedBy(loginId);
        if (!value.getPosCode().equals(before.posCode()) &&
                positionMapper.countUserReferences(before.stdTypeCode(), before.posCode()) > 0) {
            throw new BusinessException(PositionErrorCode.POSITION_IN_USE);
        }
        validateDeactivation(before, value.getUseYn());
        validate(value, request.getApplySysCodes());
        if (value.isDraft()) value.setUseYn(YesNo.N);
        save(value, request.getVersion());
        replaceSystems(id, request.getApplySysCodes(), loginId);
        PositionResponse after = response(find(id), today());
        history(before, after, value.isDraft() ? "DRAFT" : "UPDATE", request.getChangeReason(), loginId);
        log.info("[직급·직책] 수정 완료: positionId={}, draft={}", id, value.isDraft());
        return after;
    }

    /** [3 단계] 삭제: 하위 기준·사용자 참조를 보호하고 삭제 스냅샷을 보존한다. */
    @Transactional // 삭제와 이력 저장 한 묶음
    public void deletePosition(Long id, PositionDeleteRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        lock(PositionStandardType.valueOf(find(id).getString("stdTypeCode")));
        PositionResponse before = response(find(id), today());
        if (!Objects.equals(before.version(), request.getVersion())) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        if (positionMapper.countChildren(id) > 0) {
            throw new BusinessException(PositionErrorCode.POSITION_HAS_CHILDREN);
        }
        if (positionMapper.countUserReferences(before.stdTypeCode(), before.posCode()) > 0) {
            throw new BusinessException(PositionErrorCode.POSITION_IN_USE);
        }
        // 실제 조건부 쓰기로 버전을 검사해 동시에 진행되는 수정도 차단한다.
        Position value = model(before);
        value.setChangeReason(request.getChangeReason());
        value.markUpdatedBy(loginId);
        save(value, request.getVersion());
        if (positionMapper.deletePosition(id) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
        history(before, null, "DELETE", request.getChangeReason(), loginId);
        log.info("[직급·직책] 삭제 완료: positionId={}, stdType={}", id, before.stdTypeCode());
    }

    /** [3 단계] 일괄 사용 변경: 없는 ID와 중복 ID는 전체 요청을 거부한다. */
    @Transactional // 일부만 변경되는 성공 방지
    public int changeUseStatus(PositionUseStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        unique(request.getIds());
        lockTypes(request.getIds());
        for (Long id : request.getIds()) {
            PositionResponse before = response(find(id), today());
            if (before.draft() && YesNo.Y.equals(request.getUseYn())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            validateDeactivation(before, request.getUseYn());
            Position value = model(before);
            value.setUseYn(request.getUseYn());
            value.setChangeReason(request.getChangeReason());
            value.markUpdatedBy(loginId);
            save(value, before.version());
            history(before, response(find(id), today()), "USE", request.getChangeReason(), loginId);
        }
        log.info("[직급·직책] 사용 여부 일괄 변경 완료: {}건, useYn={}", request.getIds().size(), request.getUseYn());
        return request.getIds().size();
    }

    /** [3 단계] 정렬: 같은 구분의 항목 모두 버전 일치해야 저장한다. */
    @Transactional // 중간 충돌이면 전체 정렬 롤백
    public int saveSortOrder(PositionSortOrderRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        unique(request.getItems().stream().map(PositionSortOrderRequest.Item::getId).toList());
        lock(request.getStdType());
        // 예외 처리기가 응답으로 변환하더라도 선행 건이 남지 않도록 모든 버전을 쓰기 전에 검증한다.
        Map<Long, PositionResponse> beforeById = new HashMap<>();
        for (PositionSortOrderRequest.Item item : request.getItems()) {
            PositionResponse before = response(find(item.getId()), today());
            if (!before.stdTypeCode().equals(request.getStdType().name())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            if (!Objects.equals(before.version(), item.getVersion())) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            beforeById.put(item.getId(), before);
        }
        for (PositionSortOrderRequest.Item item : request.getItems()) {
            PositionResponse before = beforeById.get(item.getId());
            Position value = model(before);
            value.setSortOrdr(item.getSortOrdr());
            value.setChangeReason("정렬순서 일괄 변경");
            value.markUpdatedBy(loginId);
            save(value, item.getVersion());
            history(before, response(find(item.getId()), today()), "ORDER", value.getChangeReason(), loginId);
        }
        log.info("[직급·직책] 정렬순서 변경 완료: stdType={}, {}건", request.getStdType(), request.getItems().size());
        return request.getItems().size();
    }

    /** [2 단계] 삭제된 ID도 보존된 이력을 조회할 수 있다. */
    public PageResponse<PositionHistoryResponse> getHistories(Long id, PositionHistorySearchRequest condition) {
        administratorChecker.requireAdministrator();
        if (condition.getFromDate() != null && condition.getToDate() != null &&
                condition.getToDate().isBefore(condition.getFromDate())) {
            throw new BusinessException(PositionErrorCode.INVALID_VALID_PERIOD);
        }
        return PageResponse.of(positionMapper.selectHistory(id, condition).stream()
                .map(PositionHistoryResponse::from).toList(), positionMapper.countHistory(id, condition), condition);
    }

    /** [2 단계] 검색조건을 그대로 재사용하고 상한 초과는 명시적으로 거부한다. */
    public ExportFile exportPositions(PositionSearchRequest condition) {
        administratorChecker.requireAdministrator();
        LocalDate date = resolveBaseDate(condition);
        if (positionMapper.countPositionPage(condition) > 100_000) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<PositionResponse> rows = responses(positionMapper.selectPositionExportList(condition), date);
        log.info("[직급·직책] 엑셀 내보내기: {}건", rows.size());
        return ExcelUtils.toExportFile("position-standards.xlsx", "직급·직책 기준", List.of(
                new ExcelColumn<>("구분", PositionResponse::stdTypeNm),
                new ExcelColumn<>("코드", PositionResponse::posCode),
                new ExcelColumn<>("명칭", PositionResponse::posNm),
                new ExcelColumn<>("영문명", PositionResponse::posNmEn),
                new ExcelColumn<>("상위 기준", PositionResponse::parentPosNm),
                new ExcelColumn<>("정렬순서", PositionResponse::sortOrdr),
                new ExcelColumn<>("사용여부", PositionResponse::useYn),
                new ExcelColumn<>("적용시작일", PositionResponse::validFrom),
                new ExcelColumn<>("적용종료일", PositionResponse::validTo),
                new ExcelColumn<>("적용시스템", row -> String.join(", ", row.applySysCodes())),
                new ExcelColumn<>("적용상태", PositionResponse::applyStatus)), rows);
    }

    /**
     * 메소드명 : lock
     * 하는 일  : 구분(직급·직책 등)의 공통코드 그룹 행을 잠그고 그룹 ID 를 돌려준다. 같은 구분을 동시에 고치는 요청을 순서대로 처리하기 위함이다.
     * @param type 기준 구분(직급·직책 등)
     * @return 공통코드 그룹 ID
     * @throws BusinessException GROUP_NOT_FOUND 그룹 없음
     * <pre>
     *  [사용처] createPosition, updatePosition, deletePosition, saveSortOrder, lockTypes
     * </pre>
     */
    private Long lock(PositionStandardType type) {
        Long groupId = positionMapper.lockGroup(type.getGroupCode());
        if (groupId == null) throw new BusinessException(PositionErrorCode.GROUP_NOT_FOUND);
        return groupId;
    }

    /**
     * 메소드명 : lockTypes
     * 하는 일  : 여러 항목이 걸친 구분을 모두 찾아 정해진 순서(정렬·중복 제거)로 잠근다. 순서를 고정해 교착(데드락)을 막는다.
     * @param ids 대상 기준 PK 목록
     * <pre>
     *  [사용처] changeUseStatus
     * </pre>
     */
    private void lockTypes(List<Long> ids) {
        ids.stream().map(id -> PositionStandardType.valueOf(find(id).getString("stdTypeCode")))
                .distinct().sorted().forEach(this::lock);
    }

    /**
     * 메소드명 : unique
     * 하는 일  : 요청 ID 목록에 중복이 있으면 거부한다. 같은 건을 두 번 처리하는 것을 막는다.
     * @param ids 대상 기준 PK 목록
     * @throws BusinessException COM_400 중복 ID
     * <pre>
     *  [사용처] changeUseStatus, saveSortOrder
     * </pre>
     */
    private void unique(List<Long> ids) {
        if (new HashSet<>(ids).size() != ids.size()) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
    }

    /** 사용 중인 직급·직책 코드는 새 발령만 막는 상태로 바꾸기 전에 기존 사용자 참조를 확인한다. */
    private void validateDeactivation(PositionResponse before, String useYn) {
        if (YesNo.Y.equals(before.useYn()) && YesNo.N.equals(useYn)
                && positionMapper.countUserReferences(before.stdTypeCode(), before.posCode()) > 0) {
            throw new BusinessException(PositionErrorCode.POSITION_IN_USE);
        }
    }

    /**
     * 메소드명 : validate
     * 하는 일  : 저장 전 업무 규칙을 검사한다. 기간 역전, 코드·명칭 중복, 적용 시스템 유효성, 상위 기준의 순환·구분·초안 여부를 확인한다.
     * @param value 저장할 기준 값
     * @param systems 적용 시스템 코드 목록
     * @throws BusinessException INVALID_VALID_PERIOD, POSITION_CODE_DUPLICATED, INVALID_SYSTEM, INVALID_PARENT
     * <pre>
     *  [사용처] createPosition, updatePosition
     * </pre>
     */
    private void validate(Position value, List<String> systems) {
        if (value.getValidTo() != null && value.getValidTo().isBefore(value.getValidFrom())) {
            throw new BusinessException(PositionErrorCode.INVALID_VALID_PERIOD);
        }
        if (positionMapper.countDuplicate(value.getCodeGrpId(), value.getPosCode(), value.getPosNm(),
                value.getPositionId()) > 0) {
            throw new BusinessException(PositionErrorCode.POSITION_CODE_DUPLICATED);
        }
        List<String> known = positionMapper.selectSystems().stream().map(row -> row.getString("sysCode")).toList();
        if (systems == null || systems.isEmpty() || new HashSet<>(systems).size() != systems.size() ||
                !known.containsAll(systems)) throw new BusinessException(PositionErrorCode.INVALID_SYSTEM);
        HashSet<Long> visited = new HashSet<>();
        if (value.getPositionId() != null) visited.add(value.getPositionId());
        Long ancestor = value.getParentPosId();
        while (ancestor != null) {
            if (!visited.add(ancestor) || visited.size() > 100) {
                throw new BusinessException(PositionErrorCode.INVALID_PARENT);
            }
            CamelHashMap parent = positionMapper.selectPosition(ancestor)
                    .orElseThrow(() -> new BusinessException(PositionErrorCode.INVALID_PARENT));
            if (!value.getStdTypeCode().equals(parent.getString("stdTypeCode")) ||
                    "DRAFT".equals(parent.getString("applyStatusCode"))) {
                throw new BusinessException(PositionErrorCode.INVALID_PARENT);
            }
            ancestor = parent.getLong("parentPosId");
        }
    }

    /**
     * 메소드명 : save
     * 하는 일  : 부가정보(tb 메타)를 신규 등록하거나 버전을 확인해 수정하고, 기준 본체를 갱신한다. 버전이 다르면 충돌로 거부한다(낙관적 잠금).
     * @param value 저장할 기준 값
     * @param version 화면이 가진 버전(0 이면 부가정보 최초 등록)
     * @throws BusinessException COM_400 버전 없음, COM_409 버전 충돌
     * <pre>
     *  [사용처] updatePosition, deletePosition, changeUseStatus, saveSortOrder
     * </pre>
     */
    private void save(Position value, Long version) {
        if (version == null) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        if (version == 0) {
            // 기존 공통코드를 처음 인사 기준에 연결할 때만 부가정보를 생성한다.
            if (find(value.getPositionId()).getLong("version") != 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            value.markCreatedBy(value.getUpdatedBy());
            positionMapper.insertMetadata(value);
        } else if (positionMapper.updateMetadata(value, version) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        if (positionMapper.updatePosition(value) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
    }

    /**
     * 메소드명 : model
     * 하는 일  : 응답 객체를 다시 저장 가능한 모델로 되돌린다. 일부 값만 바꾸는 수정(사용 여부·정렬)에서 기존 값을 그대로 유지하기 위함이다.
     * @param source 변경 전 응답
     * @return 저장용 기준 모델
     * <pre>
     *  [사용처] deletePosition, changeUseStatus, saveSortOrder
     * </pre>
     */
    private Position model(PositionResponse source) {
        Position value = new Position();
        value.setPositionId(source.positionId());
        value.setStdTypeCode(source.stdTypeCode());
        value.setPosCode(source.posCode());
        value.setPosNm(source.posNm());
        value.setPosNmEn(source.posNmEn());
        value.setParentPosId(source.parentPosId());
        value.setSortOrdr(source.sortOrdr());
        value.setValidFrom(source.validFrom() == null ? today() : source.validFrom());
        value.setValidTo(source.validTo());
        value.setUseYn(source.useYn());
        value.setDraft(source.draft());
        value.setRemark(source.remark());
        return value;
    }

    /**
     * 메소드명 : replaceSystems
     * 하는 일  : 기준에 연결된 적용 시스템 매핑을 모두 지우고 요청 목록으로 다시 등록한다.
     * @param id 기준 PK
     * @param codes 적용 시스템 코드 목록
     * @param loginId 수행자 로그인 ID
     * @throws BusinessException INVALID_SYSTEM 매핑 등록 실패
     * <pre>
     *  [사용처] createPosition, updatePosition
     * </pre>
     */
    private void replaceSystems(Long id, List<String> codes, String loginId) {
        positionMapper.deleteMappings(id);
        for (String code : codes) {
            if (positionMapper.insertMapping(id, code, loginId) != 1) {
                throw new BusinessException(PositionErrorCode.INVALID_SYSTEM);
            }
        }
    }

    /**
     * 메소드명 : history
     * 하는 일  : 변경 전·후 값을 JSON 으로 남기는 기준 변경 이력을 기록한다. 삭제는 after 가 없으므로 before 를 기준으로 키를 쓴다.
     * @param before 변경 전 응답(등록이면 null)
     * @param after 변경 후 응답(삭제면 null)
     * @param action 행위 코드(CREATE·UPDATE·DELETE 등)
     * @param reason 변경 사유
     * @param loginId 수행자 로그인 ID
     * <pre>
     *  [사용처] createPosition, updatePosition, deletePosition, changeUseStatus, saveSortOrder
     * </pre>
     */
    private void history(PositionResponse before, PositionResponse after, String action, String reason, String loginId) {
        PositionResponse target = after == null ? before : after;
        positionMapper.insertHistory(target.positionId(), target.stdTypeCode(), target.posCode(), action, reason,
                JsonUtils.toJson(before), JsonUtils.toJson(after), loginId);
    }

    /**
     * 메소드명 : find
     * 하는 일  : PK 로 기준 1건을 조회하고 없으면 예외를 던진다.
     * @param id 기준 PK
     * @return 기준 행
     * @throws BusinessException POSITION_NOT_FOUND 기준 없음
     * <pre>
     *  [사용처] PositionService 내부 전체
     * </pre>
     */
    private CamelHashMap find(Long id) {
        return positionMapper.selectPosition(id)
                .orElseThrow(() -> new BusinessException(PositionErrorCode.POSITION_NOT_FOUND));
    }

    /**
     * 메소드명 : response
     * 하는 일  : 조회 행 1건을 응답 객체로 변환한다(적용 시스템·적용 상태 포함).
     * @param row 조회 행
     * @param date 적용 상태 판단 기준일
     * @return 기준 응답
     * <pre>
     *  [사용처] create·update·delete 등
     * </pre>
     */
    private PositionResponse response(CamelHashMap row, LocalDate date) {
        return responses(List.of(row), date).get(0);
    }

    /**
     * 메소드명 : responses
     * 하는 일  : 조회 행 목록을 응답 객체 목록으로 변환한다. 적용 시스템 매핑은 100건씩 묶어 한 번에 조회해 N+1 쿼리를 피한다.
     * @param rows 조회 행 목록
     * @param date 적용 상태 판단 기준일
     * @return 기준 응답 목록
     * <pre>
     *  [사용처] searchPositions, exportPositions, response
     * </pre>
     */
    private List<PositionResponse> responses(List<CamelHashMap> rows, LocalDate date) {
        if (rows.isEmpty()) return List.of();
        Map<Long, List<String>> mappings = new HashMap<>();
        // SQL IN 크기를 제한해 대량 엑셀에서도 드라이버 매개변수 상한을 넘지 않는다.
        List<Long> ids = rows.stream().map(row -> row.getLong("positionId")).toList();
        for (List<Long> batch : com.ruda.wcp.global.util.ListUtils.partition(ids, 100)) {
            for (CamelHashMap mapping : positionMapper.selectMappings(batch)) {
                mappings.computeIfAbsent(mapping.getLong("cmmnCodeId"), key -> new ArrayList<>())
                        .add(mapping.getString("sysCode"));
            }
        }
        return rows.stream().map(row -> PositionResponse.from(row,
                mappings.getOrDefault(row.getLong("positionId"), List.of()), date)).toList();
    }

    /**
     * 메소드명 : resolveBaseDate
     * 하는 일  : 검색 조건에 기준일이 없으면 오늘(Asia/Seoul)로 채워 돌려준다.
     * @param condition 검색 조건
     * @return 기준일
     * <pre>
     *  [사용처] searchPositions, exportPositions
     * </pre>
     */
    private LocalDate resolveBaseDate(PositionSearchRequest condition) {
        if (condition.getBaseDate() == null) condition.setBaseDate(today());
        return condition.getBaseDate();
    }

    /**
     * 메소드명 : today
     * 하는 일  : 오늘 날짜(Asia/Seoul)를 돌려준다. 서버 시간대에 영향받지 않도록 공통 DateTimeUtils 를 사용한다.
     * @return 오늘 날짜
     * <pre>
     *  [사용처] PositionService 내부
     * </pre>
     */
    private LocalDate today() { return DateTimeUtils.now().toLocalDate(); }
}

/* 코드 리뷰: 공통코드·부가정보·매핑·이력은 한 트랜잭션이며 모든 API에 관리자 확인을 적용한다.
 * 핵심 개념: 낙관적 잠금은 정수 버전으로 충돌을 검출한다. 그룹 잠금은 코드 중복과 계층 순환 동시 변경을 보호한다. */

/* ============================================================================
 * [코드 리뷰] 인사 기준정보(직급·직책 등) 서비스. 데이터 흐름: 관리자 확인 → 유형별 잠금 → 검증(코드 중복·유효기간) → 저장 → 사유·전후 값 이력.
 * - 같은 트랜잭션에서 이력을 남겨 변경과 이력이 항상 일치한다. 정렬 변경·사용 상태 변경은 대상 ID 를 한꺼번에 검증한다.
 * - TODO:[개선안] 360줄이라 변경·정렬·내보내기를 나누면 읽기 쉽다(승인 후).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 유형별 잠금: 같은 종류의 기준정보를 동시에 바꾸지 못하게 잠가 정렬·코드 중복 충돌을 막는다.
 * 2) 이력 일치: 변경과 이력 기록을 한 트랜잭션에 묶어 둘 중 하나만 남는 일이 없게 한다.
 * ============================================================================
 */
