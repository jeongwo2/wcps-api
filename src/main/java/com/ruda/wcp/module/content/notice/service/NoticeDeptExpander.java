package com.ruda.wcp.module.content.notice.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeDeptExpander
 * 프로그램 목적: 공지 대상 부서의 하위 부서 펼치기
 *  - 업무 설명: 부서 트리를 한 번 읽어 선택 부서와(하위 포함 시) 모든 하위 부서 ID 를 모은다. 조회 전용이며 대상 인원·열람 집계가 함께 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 하위 부서 펼치기
 * 코딩 순서 : ① 부모→자식 맵 구성 ② 선택 부서별 너비 우선 탐색
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional
public class NoticeDeptExpander {

    private final NoticeAdminMapper mapper;

    // ================================================================== 하위 부서 펼치기

    /** 선택 부서와 그 하위 부서(include_sub=Y)의 ID 를 부모-자식 관계로 펼친다. 순환은 방문 집합으로 끊는다. */
    public List<Long> expandDepts(Collection<NoticeAdminRequests.Target> targets) {
        Map<Long, List<Long>> children = new HashMap<>();
        for (CamelHashMap d : mapper.selectDeptParents()) {
            Long parent = d.getLong("parentId");
            if (parent != null) {
                children.computeIfAbsent(parent, k -> new ArrayList<>()).add(d.getLong("deptId"));
            }
        }
        Set<Long> result = new LinkedHashSet<>();
        for (NoticeAdminRequests.Target t : targets) {
            Deque<Long> queue = new ArrayDeque<>(List.of(t.deptId()));
            while (!queue.isEmpty()) {
                Long id = queue.poll();
                if (result.add(id) && !YesNo.N.equals(t.includeSubYn())) {
                    queue.addAll(children.getOrDefault(id, List.of()));
                }
            }
        }
        return new ArrayList<>(result);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 선택 부서 목록을 하위 부서까지 펼친 ID 목록으로 바꾼다.
 * - 데이터 흐름: 대상 목록 → 부서 부모 조회 → 너비 우선 탐색 → ID 목록
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 너비 우선 탐색: 큐로 한 층씩 내려가며 자식 부서를 모은다.
 * 2) LinkedHashSet: 순서를 유지하며 중복을 제거한다(겹치는 부서가 있어도 한 번만 센다).
 * ============================================================================
 */
