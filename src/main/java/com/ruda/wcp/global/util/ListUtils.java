package com.ruda.wcp.global.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.ListUtils
 * 프로그램 목적: 목록 분할·중복 검사/제거·그룹핑·변경분 비교·트리 구성 등 컬렉션 공통 처리를 제공한다.
 *  - 업무 설명: IN 절 분할 조회, 권한-메뉴 저장 시 추가·삭제 비교, 요청 ID 중복 검사, 메뉴·부서 트리 구성 등에 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) partition·hasDuplicates·distinctBy  2) toMap·groupBy  3) diff·buildTree
 * 코딩 순서 : ① null 안전 처리 → ② 순서 유지 컬렉션(LinkedHashMap) → ③ 결과는 변경 불가 목록
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.12  WCPS    트리 공통 기능 추가 (ancestorIds·filterWithAncestors: 메뉴·부서 공용)
 * ============================================================================
 */
/**
 * List 유틸 (분할, 중복 제거, 그룹핑, 변경분 비교, 트리 구성).
 * 비어 있음 확인은 Spring {@code CollectionUtils.isEmpty(list)} 를 사용한다.
 * <pre>
 * partition(ids, 500)                         → 500개씩 나눈 목록 (IN 절·배치 INSERT)
 * hasDuplicates(menuIds)                      → 중복 값이 있으면 true (요청 목록 검증)
 * distinctBy(list, User::getLoginId)          → 키 기준 중복 제거 (첫 항목 유지)
 * toMap(list, Code::getCodeVal)               → 순서 유지 Map (키 중복이면 첫 항목)
 * groupBy(list, Code::getCodeGrpId)           → 순서 유지 그룹
 * diff(saved, requested, AuthorMenu::getMenuId) → 추가·삭제·유지 분리 (권한-메뉴 저장 등)
 * buildTree(menus, Menu::getMenuId, Menu::getUpperMenuId, Menu::setChildren) → 최상위 목록
 * ancestorIds(byId, parentId, parentIdFn)  → 자기부터 최상위까지 PK (순환 검사: 결과에 이동 대상이 있으면 순환)
 * filterWithAncestors(rows, match, idFn, parentIdFn) → 일치 항목 + 상위 경로 (트리 검색)
 * </pre>
 */
public final class ListUtils {

    /** 변경분 비교 결과. */
    public record Diff<T>(List<T> added, List<T> removed, List<T> retained) {
    }

    private ListUtils() {
    }

    /** null 이면 빈 목록 (변경 불가). */
    public static <T> List<T> emptyIfNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    /** 첫 항목, 없으면 null. */
    public static <T> T firstOrNull(List<T> list) {
        return list == null || list.isEmpty() ? null : list.get(0);
    }

    /** size 개씩 분할 (마지막 묶음은 더 작을 수 있음). */
    public static <T> List<List<T>> partition(List<T> list, int size) {
        if (size < 1) {
            throw new IllegalArgumentException("분할 크기는 1 이상이어야 합니다.");
        }
        List<T> source = emptyIfNull(list);
        List<List<T>> result = new ArrayList<>((source.size() + size - 1) / size);
        for (int start = 0; start < source.size(); start += size) {
            result.add(List.copyOf(source.subList(start, Math.min(start + size, source.size()))));
        }
        return result;
    }

    /** 중복 값이 하나라도 있으면 true. null·빈 목록은 false. (equals 기준, null 원소도 비교) */
    public static boolean hasDuplicates(Collection<?> items) {
        if (items == null || items.isEmpty()) {
            return false;
        }
        Set<Object> seen = new HashSet<>();
        for (Object item : items) {
            // Set.add 는 이미 있는 값이면 false → 첫 중복에서 바로 종료 (전체 복사·크기 비교보다 빠름)
            if (!seen.add(item)) {
                return true;
            }
        }
        return false;
    }

    /** 키 기준 중복 제거 (처음 나온 항목 유지, 순서 유지). */
    public static <T, K> List<T> distinctBy(Collection<T> items, Function<T, K> keyFn) {
        if (items == null) {
            return List.of();
        }
        Set<K> seen = new HashSet<>();
        return items.stream().filter(item -> seen.add(keyFn.apply(item))).toList();
    }

    /** 키 → 항목 Map (순서 유지, 키 중복이면 첫 항목). */
    public static <T, K> Map<K, T> toMap(Collection<T> items, Function<T, K> keyFn) {
        Map<K, T> result = new LinkedHashMap<>();
        if (items != null) {
            items.forEach(item -> result.putIfAbsent(keyFn.apply(item), item));
        }
        return result;
    }

    /** 키별 그룹 (순서 유지). */
    public static <T, K> Map<K, List<T>> groupBy(Collection<T> items, Function<T, K> keyFn) {
        Map<K, List<T>> result = new LinkedHashMap<>();
        if (items != null) {
            items.forEach(item -> result.computeIfAbsent(keyFn.apply(item), k -> new ArrayList<>()).add(item));
        }
        return result;
    }

    /**
     * 기존 목록과 요청 목록을 키로 비교한다.
     * added = 요청에만 있음(INSERT), removed = 기존에만 있음(DELETE), retained = 양쪽에 있음(요청 쪽 항목, UPDATE 대상).
     */
    public static <T, K> Diff<T> diff(Collection<T> saved, Collection<T> requested, Function<T, K> keyFn) {
        Map<K, T> savedMap = toMap(saved, keyFn);
        Map<K, T> requestedMap = toMap(requested, keyFn);
        List<T> added = new ArrayList<>();
        List<T> retained = new ArrayList<>();
        requestedMap.forEach((key, item) -> (savedMap.containsKey(key) ? retained : added).add(item));
        List<T> removed = savedMap.entrySet().stream()
                .filter(entry -> !requestedMap.containsKey(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        return new Diff<>(List.copyOf(added), removed, List.copyOf(retained));
    }

    /**
     * 평면 목록(id, 상위 id) → 트리. 상위 id 가 null 이거나 목록에 없으면 최상위로 둔다.
     * 입력 순서(정렬 순서)를 그대로 유지한다. 자기 자신을 상위로 가리키는 항목은 최상위로 둔다.
     */
    public static <T, K> List<T> buildTree(List<T> items, Function<T, K> idFn, Function<T, K> parentIdFn,
            BiConsumer<T, List<T>> childrenSetter) {
        Map<K, T> byId = toMap(items, idFn);
        Map<K, List<T>> children = new LinkedHashMap<>();
        List<T> roots = new ArrayList<>();
        for (T item : emptyIfNull(items)) {
            K parentId = parentIdFn.apply(item);
            if (parentId == null || !byId.containsKey(parentId) || Objects.equals(parentId, idFn.apply(item))) {
                roots.add(item);
            } else {
                children.computeIfAbsent(parentId, k -> new ArrayList<>()).add(item);
            }
        }
        for (T item : emptyIfNull(items)) {
            childrenSetter.accept(item, children.getOrDefault(idFn.apply(item), new ArrayList<>()));
        }
        return roots;
    }

    // [변경 2026.11.12] 신규: 메뉴·부서 트리의 순환 검사·검색이 같은 로직을 쓰도록 공통화
    /**
     * 메소드명 : ancestorIds
     * 하는 일  : startId 부터 최상위까지 거슬러 올라간 PK 목록 (자기 자신 포함, 순서 유지). 데이터가 순환해도 멈춘다
     * @param byId       PK → 항목 Map (toMap 결과)
     * @param startId    시작 PK (null 이면 빈 목록)
     * @param parentIdFn 상위 PK 추출 함수
     * @return 시작 → 최상위 순서의 PK 집합
     * <pre>
     *  [사용처] 상위 변경 순환 검사 (ancestorIds(byId, 새상위, ...).contains(자기 PK) 이면 순환), 트리 검색 상위 경로
     * </pre>
     */
    public static <T, K> Set<K> ancestorIds(Map<K, T> byId, K startId, Function<T, K> parentIdFn) {
        Set<K> path = new LinkedHashSet<>();
        // Set.add 가 false(이미 방문) 면 순환 → 종료. 목록에 없는 PK 를 만나도 종료
        for (K current = startId; current != null && path.add(current); ) {
            T item = byId.get(current);
            current = item == null ? null : parentIdFn.apply(item);
        }
        return path;
    }

    /**
     * 메소드명 : filterWithAncestors
     * 하는 일  : 조건에 맞는 항목과 그 상위 경로만 남긴다 (트리 모양 유지, 원래 순서 유지)
     * @param items      평면 목록
     * @param match      검색 조건
     * @param idFn       PK 추출
     * @param parentIdFn 상위 PK 추출
     * @return 남길 항목 목록
     */
    public static <T, K> List<T> filterWithAncestors(List<T> items, Predicate<T> match, Function<T, K> idFn,
            Function<T, K> parentIdFn) {
        Map<K, T> byId = toMap(items, idFn);
        Set<K> keep = new HashSet<>();
        for (T item : emptyIfNull(items)) {
            if (match.test(item)) {
                keep.addAll(ancestorIds(byId, idFn.apply(item), parentIdFn));
            }
        }
        return emptyIfNull(items).stream().filter(item -> keep.contains(idFn.apply(item))).toList();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) partition·hasDuplicates·distinctBy  2) toMap·groupBy  3) diff·buildTree·ancestorIds·filterWithAncestors
 * - 데이터 흐름 : 목록 → 키 함수 → Map/그룹/비교/트리 결과.
 * - 개선 포인트 : 비어 있음 확인은 Spring CollectionUtils.isEmpty 를 사용한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Set.add 반환값 : 이미 있는 값이면 false 를 돌려준다. 중복 검사·중복 제거를 한 번의 순회로 처리할 수 있다.
 * 2) LinkedHashMap : HashMap 은 순서가 보장되지 않는다. 화면 정렬 순서를 지켜야 하면 넣은 순서를 유지하는 LinkedHashMap 을 쓴다.
 * ============================================================================
 */
