package com.ruda.wcp.module.access.menu.service;

import static org.assertj.core.api.Assertions.*;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MenuIdPolicyTest {
    @Test void readsLevelAndParentFromBlocks() {
        assertThat(MenuIdPolicy.level(101000000)).isEqualTo(1);
        assertThat(MenuIdPolicy.parent(101000000)).isNull();
        assertThat(MenuIdPolicy.level(101001000)).isEqualTo(2);
        assertThat(MenuIdPolicy.parent(101001000)).isEqualTo(101000000);
        assertThat(MenuIdPolicy.level(101001002)).isEqualTo(3);
        assertThat(MenuIdPolicy.parent(101001002)).isEqualTo(101001000);
        assertThatThrownBy(() -> MenuIdPolicy.level(101000001)).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void avoidsOccupiedDescendantBlocksAndRejectsFourthLevel() {
        assertThat(MenuIdPolicy.next(null, Set.of(101001001L))).isEqualTo(102000000);
        assertThat(MenuIdPolicy.next(101000000L, Set.of(101001001L))).isEqualTo(101002000);
        assertThat(MenuIdPolicy.next(101001000L, Set.of(101001001L))).isEqualTo(101001002);
        assertThatThrownBy(() -> MenuIdPolicy.next(101001001L, Set.of())).isInstanceOf(IllegalArgumentException.class);
    }
}
