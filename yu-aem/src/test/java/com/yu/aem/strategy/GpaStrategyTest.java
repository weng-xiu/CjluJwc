package com.yu.aem.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.yu.aem.domain.AemGpaScoreMapping;

/**
 * GPA 计算策略测试（G5 覆盖率爬坡 · V6.34 · yu-aem）。
 *
 * <p>GPA 是毕业审核、学业预警、门户成绩页的共同输入，算错一位小数就是错判，故按「边界值 + 分段全覆盖」锁定：
 * 中国标准（60 分起 1.0，每 10 分 1 个绩点四舍五入）与 4.0 制（九段）逐段取上下边界；
 * 自定义映射锁定「按 sortOrder 升序、区间左闭右闭、空区间跳过、无命中返回 0 与空等级」；
 * 工厂锁定初始化注册两套内置策略、空策略不入表、自定义映射可覆盖同码策略。</p>
 *
 * @author G5
 */
class GpaStrategyTest
{
    @Nested
    @DisplayName("中国标准 GPA")
    class ChinaStandard
    {
        private final ChinaStandardGpaStrategy strategy = new ChinaStandardGpaStrategy();

        @Test
        @DisplayName("60 分以下为 0，60 分起按分数/10-5 四舍五入")
        void calculatesByScoreDividedByTenMinusFive()
        {
            assertEquals(0.00, strategy.calculate(59.99));
            assertEquals(1.00, strategy.calculate(60));
            assertEquals(3.55, strategy.calculate(85.5));
            assertEquals(4.00, strategy.calculate(90));
            assertEquals(5.00, strategy.calculate(100));
        }

        @Test
        @DisplayName("等级按 90/80/70/60 四档划分")
        void mapsGradeLevel()
        {
            assertEquals("优秀", strategy.getGradeLevel(90));
            assertEquals("良好", strategy.getGradeLevel(89.9));
            assertEquals("中等", strategy.getGradeLevel(70));
            assertEquals("及格", strategy.getGradeLevel(60));
            assertEquals("不及格", strategy.getGradeLevel(0));
        }

        @Test
        @DisplayName("算法代码固定为 CN_STANDARD")
        void exposesAlgorithmCode()
        {
            assertEquals("CN_STANDARD", strategy.getAlgorithmCode());
        }
    }

    @Nested
    @DisplayName("4.0 制 GPA")
    class FourScale
    {
        private final FourScaleGpaStrategy strategy = new FourScaleGpaStrategy();

        @Test
        @DisplayName("九段绩点逐段取上下边界")
        void calculatesNineSegments()
        {
            assertEquals(4.00, strategy.calculate(90));
            assertEquals(3.70, strategy.calculate(85));
            assertEquals(3.30, strategy.calculate(82));
            assertEquals(3.00, strategy.calculate(78));
            assertEquals(2.70, strategy.calculate(75));
            assertEquals(2.30, strategy.calculate(72));
            assertEquals(2.00, strategy.calculate(68));
            assertEquals(1.50, strategy.calculate(64));
            assertEquals(1.00, strategy.calculate(60));
            assertEquals(0.00, strategy.calculate(59.9));
        }

        @Test
        @DisplayName("等级字母与分段一一对应")
        void mapsGradeLetters()
        {
            assertEquals("A", strategy.getGradeLevel(95));
            assertEquals("A-", strategy.getGradeLevel(85));
            assertEquals("B+", strategy.getGradeLevel(82));
            assertEquals("B", strategy.getGradeLevel(78));
            assertEquals("B-", strategy.getGradeLevel(75));
            assertEquals("C+", strategy.getGradeLevel(72));
            assertEquals("C", strategy.getGradeLevel(68));
            assertEquals("C-", strategy.getGradeLevel(64));
            assertEquals("D", strategy.getGradeLevel(60));
            assertEquals("F", strategy.getGradeLevel(59.9));
        }

        @Test
        @DisplayName("算法代码固定为 GPA_4_0")
        void exposesAlgorithmCode()
        {
            assertEquals("GPA_4_0", strategy.getAlgorithmCode());
        }
    }

    @Nested
    @DisplayName("自定义映射 GPA")
    class CustomMapping
    {
        @Test
        @DisplayName("构造时按 sortOrder 升序排序，区间左闭右闭命中")
        void sortsMappingsAndMatchesInclusiveRange()
        {
            AemGpaScoreMapping high = mapping("90", "100", "4.0", "A", 2);
            AemGpaScoreMapping low = mapping("60", "89", "2.0", "B", 1);
            CustomMappingGpaStrategy strategy = new CustomMappingGpaStrategy("CUSTOM_X",
                    new ArrayList<>(Arrays.asList(high, low)));

            assertEquals(2.0, strategy.calculate(60));
            assertEquals(2.0, strategy.calculate(89));
            assertEquals(4.0, strategy.calculate(90));
            assertEquals(4.0, strategy.calculate(100));
            assertEquals("B", strategy.getGradeLevel(60));
            assertEquals("A", strategy.getGradeLevel(95));
            assertEquals("CUSTOM_X", strategy.getAlgorithmCode());
        }

        @Test
        @DisplayName("无命中区间返回 0 绩点与空等级")
        void returnsZeroWhenNoRangeMatches()
        {
            CustomMappingGpaStrategy strategy = new CustomMappingGpaStrategy("CUSTOM_Y",
                    new ArrayList<>(Arrays.asList(mapping("80", "90", "3.0", "B", 1))));

            assertEquals(0.00, strategy.calculate(79.9));
            assertEquals("", strategy.getGradeLevel(95));
        }

        @Test
        @DisplayName("映射为空或分数区间缺边时一律不命中")
        void ignoresNullMappingsAndIncompleteRanges()
        {
            CustomMappingGpaStrategy nullStrategy = new CustomMappingGpaStrategy("CUSTOM_NULL", null);
            assertEquals(0.00, nullStrategy.calculate(90));
            assertEquals("", nullStrategy.getGradeLevel(90));

            AemGpaScoreMapping noMin = mapping(null, "100", "4.0", "A", 1);
            AemGpaScoreMapping noMax = mapping("0", null, "1.0", "D", 2);
            CustomMappingGpaStrategy incomplete = new CustomMappingGpaStrategy("CUSTOM_BAD",
                    new ArrayList<>(Arrays.asList(noMin, noMax)));

            assertEquals(0.00, incomplete.calculate(90));
        }

        @Test
        @DisplayName("命中区间但绩点为空时返回 0，等级仍取映射值")
        void handlesNullGradePoint()
        {
            AemGpaScoreMapping mapping = mapping("60", "100", null, "P", 1);
            CustomMappingGpaStrategy strategy = new CustomMappingGpaStrategy("CUSTOM_P",
                    new ArrayList<>(Arrays.asList(mapping)));

            assertEquals(0.00, strategy.calculate(80));
            assertEquals("P", strategy.getGradeLevel(80));
        }

        private AemGpaScoreMapping mapping(String min, String max, String point, String level, Integer sortOrder)
        {
            AemGpaScoreMapping mapping = new AemGpaScoreMapping();
            mapping.setMinScore(min == null ? null : new BigDecimal(min));
            mapping.setMaxScore(max == null ? null : new BigDecimal(max));
            mapping.setGradePoint(point == null ? null : new BigDecimal(point));
            mapping.setGradeLevel(level);
            mapping.setSortOrder(sortOrder);
            return mapping;
        }
    }

    @Nested
    @DisplayName("策略工厂")
    class Factory
    {
        @Test
        @DisplayName("初始化注册两套内置策略，按代码可取")
        void registersBuiltInStrategies()
        {
            GpaStrategyFactory factory = new GpaStrategyFactory();
            factory.init();

            assertTrue(factory.containsStrategy("CN_STANDARD"));
            assertTrue(factory.containsStrategy("GPA_4_0"));
            assertSame(ChinaStandardGpaStrategy.class, factory.getStrategy("CN_STANDARD").getClass());
            assertSame(FourScaleGpaStrategy.class, factory.getStrategy("GPA_4_0").getClass());
            assertFalse(factory.containsStrategy("UNKNOWN"));
            assertNull(factory.getStrategy("UNKNOWN"));
        }

        @Test
        @DisplayName("注册空策略被忽略，自定义映射可按同码覆盖")
        void ignoresNullAndOverridesByCode()
        {
            GpaStrategyFactory factory = new GpaStrategyFactory();
            factory.init();

            factory.register(null);
            assertFalse(factory.containsStrategy(null));

            List<AemGpaScoreMapping> mappings = new ArrayList<>();
            AemGpaScoreMapping mapping = new AemGpaScoreMapping();
            mapping.setMinScore(new BigDecimal("60"));
            mapping.setMaxScore(new BigDecimal("100"));
            mapping.setGradePoint(new BigDecimal("3.5"));
            mapping.setGradeLevel("B");
            mapping.setSortOrder(1);
            mappings.add(mapping);

            factory.registerCustomStrategy("CN_STANDARD", mappings);

            assertEquals(3.5, factory.getStrategy("CN_STANDARD").calculate(80));
            assertSame(CustomMappingGpaStrategy.class, factory.getStrategy("CN_STANDARD").getClass());
        }
    }
}
