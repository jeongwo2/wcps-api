package com.ruda.wcp.module.access.menu.service;

import java.util.Set;

/**
 * 메뉴 ID를 AAA BBB CCC(9자리)로 구성한다. 000 블록으로 레벨과 상위를 판별한다.
 * 표시 순서(sort_ordr)는 식별자와 별개이므로 정렬 변경 시 재채번하지 않는다.
 */
public final class MenuIdPolicy {
    private MenuIdPolicy() { }

    /**
     * 메소드명 : level
     * 하는 일  : 메뉴 ID(9자리)의 단계를 계산한다. 끝 6자리가 0 이면 1단계, 끝 3자리가 0 이면 2단계, 그 외는 3단계이며 중간이 비어 있으면 잘못된 ID 다.
     * @param id 메뉴 ID
     * @return 메뉴 단계(1~3)
     * @throws BusinessException IllegalArgumentException ID 형식 오류
     * <pre>
     *  [사용처] parent, next
     * </pre>
     */
    public static int level(long id) {
        if (id < 100_000_000L || id > 999_999_999L) throw new IllegalArgumentException("메뉴 ID는 9자리여야 합니다.");
        if (id % 1_000_000L == 0) return 1;
        if (id % 1_000L == 0) return 2;
        if (id / 1_000L % 1_000L == 0) throw new IllegalArgumentException("메뉴 ID의 중간 블록이 비어 있습니다.");
        return 3;
    }

    /**
     * 메소드명 : parent
     * 하는 일  : 메뉴 ID 의 상위 메뉴 ID 를 계산한다. 1단계는 상위가 없어 null 이다.
     * @param id 메뉴 ID
     * @return 상위 메뉴 ID 또는 null
     * <pre>
     *  [사용처] MenuService 의 상위 검증·재배치
     * </pre>
     */
    public static Long parent(long id) {
        return switch (level(id)) {
            case 1 -> null;
            case 2 -> id / 1_000_000L * 1_000_000L;
            default -> id / 1_000L * 1_000L;
        };
    }

    /** 사용 중인 하위 블록까지 확인해 신규 메뉴에 비어 있는 식별 블록을 배정한다. */
    public static long next(Long parent, Set<Long> used) {
        int level = parent == null ? 0 : level(parent);
        if (level == 3) throw new IllegalArgumentException("메뉴는 3레벨까지만 등록할 수 있습니다.");
        long step = level == 0 ? 1_000_000L : level == 1 ? 1_000L : 1L;
        long first = parent == null ? 101_000_000L : parent + step;
        long limit = parent == null ? 1_000_000_000L : parent + step * 1_000L;
        for (long candidate = first; candidate < limit; candidate += step) {
            long from = candidate;
            if (used.stream().noneMatch(id -> id >= from && id < from + step)) return candidate;
        }
        throw new IllegalArgumentException("상위 메뉴의 채번 공간을 모두 사용했습니다.");
    }
}
