package com.ruda.wcp.shared.code;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.shared.code.CodeProvider
 * 프로그램 목적: 공통코드(tb_cmmn_code_grp / tb_cmmn_code)를 조회하는 단일 창구. 콤보박스 목록·코드명 변환·값 검증을 한 곳에서 처리한다.
 *               코드 조회마다 DB 를 치지 않도록 전체 코드를 메모리에 올려 두고 일정 시간(TTL)마다 또는 변경 즉시 다시 읽는다.
 *  - 업무 설명: 상태·유형·구분 같은 코드성 데이터는 모두 코드표에서 읽는다. 업무 코드에 코드값 목록·이름을 직접 쓰지 않는다.
 * -----------------------------------------------------------------------
 *  - 책임      : 코드 목록·이름·유효성·확장속성 조회, 캐시 갱신
 *  - 허용 의존 : global.util(CamelHashMap), shared.code.CodeMapper / 업무(module) 참조 금지
 *  - 변경 영향 : @CommonCode 검증, 코드 키 점검(CodeKeyChecker), 코드값을 검증·표시하는 모든 Service
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 그룹별 코드 목록  2) 값 유효성·코드명 조회  3) 캐시 갱신(refresh)
 * 코딩 순서 : ① 전체 조회(CodeMapper) → ② 그룹별 맵으로 캐시 → ③ TTL 지나면 재조회 → ④ 코드 변경 시 refresh()
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성
 * ============================================================================
 */
@Component // 공통코드 조회 Bean 등록 (싱글톤 - 캐시를 모든 요청이 공유)
public class CodeProvider {

    /** 캐시 유효 시간. 다른 서버에서 코드가 바뀌어도 이 시간 안에 반영된다 (같은 서버에서 바꾼 경우는 refresh() 로 즉시 반영). */
    private static final Duration TTL = Duration.ofMinutes(5);

    private final CodeMapper codeMapper;

    // volatile: 갱신 스레드가 새 스냅샷을 대입하면 다른 스레드가 즉시 보게 한다 (스냅샷은 불변이라 별도 잠금이 필요 없다)
    private volatile Snapshot snapshot = new Snapshot(Map.of(), 0L);

    public CodeProvider(CodeMapper codeMapper) { // 생성자 주입
        this.codeMapper = codeMapper;
    }

    /**
     * 메소드명 : getCodes
     * 하는 일  : 코드그룹의 사용 중인 코드 목록을 정렬 순서대로 돌려준다 (콤보박스·검색 조건용).
     * @param groupCode 코드그룹 코드 (CodeKeys.그룹.GROUP)
     * @return 코드 목록 (그룹이 없거나 비어 있으면 빈 목록)
     */
    public List<CodeItem> getCodes(String groupCode) {
        return current().groups().getOrDefault(groupCode, List.of());
    }

    /**
     * 메소드명 : isValid
     * 하는 일  : 값이 그 그룹의 사용 중인 코드인지 검사한다 (서버 입력 검증용).
     * @param groupCode 코드그룹 코드
     * @param value     검사할 값
     * @return 사용 중인 코드면 true (null·빈 값은 false)
     */
    public boolean isValid(String groupCode, String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        return getCodes(groupCode).stream().anyMatch(item -> item.value().equals(value));
    }

    /**
     * 메소드명 : getName
     * 하는 일  : 코드값을 코드명으로 바꾼다 (화면 표시용). 등록되지 않은 값은 값 그대로 돌려줘 화면이 비지 않게 한다.
     * @param groupCode 코드그룹 코드
     * @param value     코드값
     * @return 코드명 (없으면 값 그대로, null 이면 null)
     */
    public String getName(String groupCode, String value) {
        return find(groupCode, value).map(CodeItem::name).orElse(value);
    }

    /**
     * 메소드명 : find
     * 하는 일  : 코드 1건을 찾는다 (확장속성 attr 조회 등).
     * @param groupCode 코드그룹 코드
     * @param value     코드값
     * @return 코드 (없으면 빈 값)
     */
    public Optional<CodeItem> find(String groupCode, String value) {
        if (value == null) {
            return Optional.empty();
        }
        return getCodes(groupCode).stream().filter(item -> item.value().equals(value)).findFirst();
    }

    /**
     * 메소드명 : refresh
     * 하는 일  : 캐시를 즉시 다시 읽는다. 코드를 등록·수정·삭제한 Service 가 변경 직후 호출한다.
     * <pre>
     *  [사용처] 코드를 직접 바꾸는 배치·테스트 (Service 는 refreshAfterCommit 사용)
     * </pre>
     */
    public void refresh() {
        this.snapshot = load();
    }

    /**
     * 메소드명 : refreshAfterCommit
     * 하는 일  : 현재 트랜잭션이 커밋된 뒤에 캐시를 다시 읽는다. 트랜잭션이 없으면 바로 읽는다.
     *            커밋 전에 읽으면 롤백될 값이 캐시에 남을 수 있어, 코드 변경 Service 는 refresh() 대신 이 메서드를 쓴다.
     * <pre>
     *  [사용처] CommonCodeService (코드그룹·코드 등록·수정·삭제)
     * </pre>
     */
    public void refreshAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            refresh();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { // 커밋이 끝난 뒤에만 실행 (롤백이면 호출되지 않는다)
                refresh();
            }
        });
    }

    // TTL 이 지났으면 다시 읽는다. 동시에 여러 스레드가 읽어도 결과가 같아 중복 로딩만 생길 뿐 잘못된 값은 만들어지지 않는다
    private Snapshot current() {
        Snapshot current = this.snapshot;
        if (System.currentTimeMillis() - current.loadedAt() > TTL.toMillis()) {
            current = load();
            this.snapshot = current;
        }
        return current;
    }

    private Snapshot load() {
        Map<String, List<CodeItem>> groups = new HashMap<>();
        for (CamelHashMap row : codeMapper.selectActiveCodes()) {
            List<String> attrs = new ArrayList<>(5);
            for (int no = 1; no <= 5; no++) {
                attrs.add(row.getString("attr" + no));
            }
            groups.computeIfAbsent(row.getString("codeGrpCode"), key -> new ArrayList<>())
                    .add(new CodeItem(row.getString("codeVal"), row.getString("codeNm"), row.getInt("sortOrdr", 0), attrs));
        }
        groups.replaceAll((key, items) -> List.copyOf(items)); // 읽기 전용으로 고정
        return new Snapshot(Map.copyOf(groups), System.currentTimeMillis());
    }

    /** 캐시 스냅샷(그룹 코드 → 코드 목록, 적재 시각). 불변이라 스레드 간 공유해도 안전하다. */
    private record Snapshot(Map<String, List<CodeItem>> groups, long loadedAt) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공통코드 조회·검증·이름 변환 창구와 메모리 캐시.
 * - 데이터 흐름: Service/검증기 → CodeProvider(캐시 적중) → 미적중·TTL 만료 시 CodeMapper → 코드표 → 불변 스냅샷으로 교체.
 * - 개선점: [주의] 기동 직후 코드표가 비어 있으면(DB 미반영) 모든 isValid 가 false → 요청이 400 으로 거부된다 (CodeKeyChecker 가 ERROR 로 알림).
 *           TODO:[개선안] 다중 서버에서 변경 즉시 전파가 필요하면 Redis Pub/Sub 등으로 refresh 신호를 보낸다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 불변 스냅샷 교체 : 캐시를 직접 수정하지 않고 새로 만든 통째 스냅샷으로 바꿔 끼우면 읽는 쪽에 잠금이 필요 없다.
 * 2) TTL(Time To Live) : 캐시를 믿는 시간. 짧으면 DB 부하가 늘고 길면 변경 반영이 늦다. 변경 즉시 반영이 필요하면 refresh() 를 함께 쓴다.
 * ============================================================================
 */
