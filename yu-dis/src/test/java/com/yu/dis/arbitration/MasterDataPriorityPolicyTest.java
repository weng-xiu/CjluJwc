package com.yu.dis.arbitration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 主数据源优先级策略测试：基线登记、注册覆盖、注销、持久化整体替换与未登记回落。
 */
class MasterDataPriorityPolicyTest
{
    @Test
    @DisplayName("基线优先级：GRAD/JW/HR/FINANCE/CARD，未登记与 null 回落默认 0")
    void baselinePriorities()
    {
        MasterDataPriorityPolicy policy = new MasterDataPriorityPolicy();
        assertEquals(100, policy.resolvePriority("GRAD"));
        assertEquals(90, policy.resolvePriority("JW"));
        assertEquals(80, policy.resolvePriority("HR"));
        assertEquals(40, policy.resolvePriority("FINANCE"));
        assertEquals(20, policy.resolvePriority("CARD"));
        assertEquals(MasterDataPriorityPolicy.DEFAULT_PRIORITY, policy.resolvePriority("UNKNOWN"));
        assertEquals(MasterDataPriorityPolicy.DEFAULT_PRIORITY, policy.resolvePriority(null));
    }

    @Test
    @DisplayName("register/unregister：新增、覆盖与注销，快照为独立副本")
    void registerOverrideUnregisterAndSnapshot()
    {
        MasterDataPriorityPolicy policy = new MasterDataPriorityPolicy();
        policy.register("NEW_SYS", 55);
        policy.register("JW", 95);
        assertEquals(55, policy.resolvePriority("NEW_SYS"));
        assertEquals(95, policy.resolvePriority("JW"));

        policy.unregister("CARD");
        assertEquals(MasterDataPriorityPolicy.DEFAULT_PRIORITY, policy.resolvePriority("CARD"));
        policy.unregister("NOT_EXISTS");

        Map<String, Integer> snap = policy.snapshot();
        assertTrue(snap.containsKey("NEW_SYS"));
        assertFalse(snap.containsKey("CARD"));
        snap.put("HACK", 999);
        assertEquals(MasterDataPriorityPolicy.DEFAULT_PRIORITY, policy.resolvePriority("HACK"),
                "快照修改不得影响内部登记表");
    }

    @Test
    @DisplayName("replaceAll：忽略 null 键与 null 值，null 入参清空基线")
    void replaceAllFiltersNulls()
    {
        MasterDataPriorityPolicy policy = new MasterDataPriorityPolicy();
        Map<String, Integer> db = new HashMap<>();
        db.put("A", 5);
        db.put(null, 7);
        db.put("B", null);

        policy.replaceAll(db);

        Map<String, Integer> snap = policy.snapshot();
        assertEquals(1, snap.size());
        assertEquals(5, snap.get("A"));
        assertEquals(5, policy.resolvePriority("A"));
        assertEquals(MasterDataPriorityPolicy.DEFAULT_PRIORITY, policy.resolvePriority("GRAD"),
                "整体替换后原基线被清空");

        policy.replaceAll(null);
        assertTrue(policy.snapshot().isEmpty());
    }
}
