package com.yu.common.utils.bean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.yu.common.annotation.Excel;
import com.yu.common.utils.date.DateUtils;

/**
 * 字段级差异比对工具测试（V8.20 覆盖率爬坡 · yu-common）：锁定选择性更新语义、噪声字段排除、
 * 标签解析、敏感字段脱敏与数值等价判定。
 */
class FieldDiffUtilsTest
{
    @Test
    @DisplayName("空对象直接返回空差异列表")
    void nullObjectsYieldEmptyChanges()
    {
        assertTrue(FieldDiffUtils.diff(null, new Sample()).isEmpty());
        assertTrue(FieldDiffUtils.diff(new Sample(), null).isEmpty());
        assertTrue(FieldDiffUtils.diff(null, null).isEmpty());
    }

    @Test
    @DisplayName("选择性更新：新值为 null 或值未变化时不产生差异")
    void selectiveUpdateSkipsNullAndEqualValues()
    {
        Sample oldBean = new Sample();
        oldBean.setName("张三");
        oldBean.setAge(85);
        Sample newBean = new Sample();
        newBean.setName("张三");
        newBean.setAge(null);

        assertTrue(FieldDiffUtils.diff(oldBean, newBean).isEmpty());
    }

    @Test
    @DisplayName("差异项使用 Excel 中文标签，缺省回退字段名，空旧值记占位符")
    void diffResolvesLabelAndNullPlaceholder()
    {
        Sample oldBean = new Sample();
        Sample newBean = new Sample();
        newBean.setName("李四");
        newBean.setPlain("hello");

        List<FieldChange> changes = FieldDiffUtils.diff(oldBean, newBean);
        assertEquals(2, changes.size());

        FieldChange nameChange = find(changes, "name");
        assertEquals("姓名", nameChange.getFieldLabel());
        assertEquals(FieldDiffUtils.NULL_VALUE, nameChange.getOldValue());
        assertEquals("李四", nameChange.getNewValue());

        FieldChange plainChange = find(changes, "plain");
        assertEquals("plain", plainChange.getFieldLabel());
        assertEquals(FieldDiffUtils.NULL_VALUE, plainChange.getOldValue());
        assertEquals("hello", plainChange.getNewValue());
    }

    @Test
    @DisplayName("默认排除审计列与展示列，跳过 static 与 transient 字段")
    void excludesNoiseStaticAndTransientFields()
    {
        Sample oldBean = new Sample();
        Sample newBean = new Sample();
        newBean.setCreateBy("admin");
        newBean.setUpdateTime("2026-12-27");
        newBean.setRemark("备注");
        newBean.setParams("{}");
        newBean.setTransientValue("t");

        assertTrue(FieldDiffUtils.diff(oldBean, newBean).isEmpty());
    }

    @Test
    @DisplayName("跟踪字段集合为空时比对全部，非空时仅比对命中字段")
    void trackedFieldsFiltersChanges()
    {
        Sample oldBean = new Sample();
        Sample newBean = new Sample();
        newBean.setName("李四");
        newBean.setPlain("hello");

        List<FieldChange> all = FieldDiffUtils.diff(oldBean, newBean, Set.of(), null);
        assertEquals(2, all.size());

        List<FieldChange> tracked = FieldDiffUtils.diff(oldBean, newBean, Set.of("name"), null);
        assertEquals(1, tracked.size());
        assertEquals("name", tracked.get(0).getFieldName());
    }

    @Test
    @DisplayName("数值按 BigDecimal 语义比较，85 与 85.0 视为未变更")
    void numericValuesCompareByBigDecimal()
    {
        Sample oldBean = new Sample();
        oldBean.setAmount(85);
        oldBean.setScore(new BigDecimal("90.0"));
        Sample newBean = new Sample();
        newBean.setAmount(new BigDecimal("85.00"));
        newBean.setScore(new BigDecimal("90"));

        assertTrue(FieldDiffUtils.diff(oldBean, newBean).isEmpty());

        newBean.setAmount(new BigDecimal("86"));
        List<FieldChange> changes = FieldDiffUtils.diff(oldBean, newBean);
        assertEquals(1, changes.size());
        assertEquals("amount", changes.get(0).getFieldName());
        assertEquals("85", changes.get(0).getOldValue());
        assertEquals("86", changes.get(0).getNewValue());
    }

    @Test
    @DisplayName("敏感字段按首尾保留掩码，短值全掩码，空占位符原样保留")
    void sensitiveFieldsAreMasked()
    {
        Sample oldBean = new Sample();
        oldBean.setPhone("13800138000");
        oldBean.setShortCode("ab");
        oldBean.setOneChar("a");
        oldBean.setBlankSensitive(" ");
        Sample newBean = new Sample();
        newBean.setPhone("13900139000");
        newBean.setShortCode("cd");
        newBean.setOneChar("b");
        newBean.setBlankSensitive("x");

        List<FieldChange> changes = FieldDiffUtils.diff(oldBean, newBean, null,
                Set.of("phone", "shortCode", "oneChar", "blankSensitive"));
        assertEquals(4, changes.size());
        FieldChange phone = find(changes, "phone");
        assertEquals("1*********0", phone.getOldValue());
        assertEquals("1*********0", phone.getNewValue());
        assertEquals("**", find(changes, "shortCode").getOldValue());
        assertEquals("**", find(changes, "shortCode").getNewValue());
        assertEquals("*", find(changes, "oneChar").getOldValue());
        assertEquals("*", find(changes, "oneChar").getNewValue());
        assertEquals(" ", find(changes, "blankSensitive").getOldValue());
        assertEquals("*", find(changes, "blankSensitive").getNewValue());

        Sample nullOld = new Sample();
        Sample withPhone = new Sample();
        withPhone.setPhone("13800138000");
        FieldChange maskedNull = find(FieldDiffUtils.diff(nullOld, withPhone, null, Set.of("phone")), "phone");
        assertEquals(FieldDiffUtils.NULL_VALUE, maskedNull.getOldValue());
        assertEquals("1*********0", maskedNull.getNewValue());
    }

    @Test
    @DisplayName("日期字段格式化为标准时间字符串，无差异时不计入")
    void dateValuesAreFormatted()
    {
        Sample oldBean = new Sample();
        oldBean.setBirthday(DateUtils.parseDate("2020-01-01 00:00:00"));
        Sample newBean = new Sample();
        newBean.setBirthday(DateUtils.parseDate("2026-12-27 10:00:00"));

        List<FieldChange> changes = FieldDiffUtils.diff(oldBean, newBean);
        assertEquals(1, changes.size());
        FieldChange change = changes.get(0);
        assertEquals("出生日期", change.getFieldLabel());
        assertEquals("2020-01-01 00:00:00", change.getOldValue());
        assertEquals("2026-12-27 10:00:00", change.getNewValue());
    }

    @Test
    @DisplayName("父类业务字段一并参与比对")
    void inheritedFieldsAreCompared()
    {
        ChildBean oldBean = new ChildBean();
        oldBean.setParentField("old");
        ChildBean newBean = new ChildBean();
        newBean.setParentField("new");

        List<FieldChange> changes = FieldDiffUtils.diff(oldBean, newBean);
        assertEquals(1, changes.size());
        assertEquals("parentField", changes.get(0).getFieldName());
        assertEquals("old", changes.get(0).getOldValue());
        assertEquals("new", changes.get(0).getNewValue());
    }

    private static FieldChange find(List<FieldChange> changes, String fieldName)
    {
        return changes.stream()
                .filter(c -> fieldName.equals(c.getFieldName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("未找到字段差异: " + fieldName));
    }

    public static class ParentBean
    {
        private String parentField;

        public String getParentField()
        {
            return parentField;
        }

        public void setParentField(String parentField)
        {
            this.parentField = parentField;
        }
    }

    public static class ChildBean extends ParentBean
    {
        private String childField;

        public String getChildField()
        {
            return childField;
        }

        public void setChildField(String childField)
        {
            this.childField = childField;
        }
    }

    public static class Sample
    {
        @Excel(name = "姓名")
        private String name;

        @Excel(name = "年龄")
        private Integer age;

        @Excel(name = "出生日期")
        private Date birthday;

        private String plain;

        private String phone;

        private String shortCode;

        private String oneChar;

        private String blankSensitive;

        private Object amount;

        private BigDecimal score;

        private String createBy;

        private String updateTime;

        private String remark;

        private String params;

        private transient String transientValue;

        private static String staticValue = "static";

        public String getName()
        {
            return name;
        }

        public void setName(String name)
        {
            this.name = name;
        }

        public Integer getAge()
        {
            return age;
        }

        public void setAge(Integer age)
        {
            this.age = age;
        }

        public Date getBirthday()
        {
            return birthday;
        }

        public void setBirthday(Date birthday)
        {
            this.birthday = birthday;
        }

        public String getPlain()
        {
            return plain;
        }

        public void setPlain(String plain)
        {
            this.plain = plain;
        }

        public String getPhone()
        {
            return phone;
        }

        public void setPhone(String phone)
        {
            this.phone = phone;
        }

        public String getShortCode()
        {
            return shortCode;
        }

        public void setShortCode(String shortCode)
        {
            this.shortCode = shortCode;
        }

        public String getOneChar()
        {
            return oneChar;
        }

        public void setOneChar(String oneChar)
        {
            this.oneChar = oneChar;
        }

        public String getBlankSensitive()
        {
            return blankSensitive;
        }

        public void setBlankSensitive(String blankSensitive)
        {
            this.blankSensitive = blankSensitive;
        }

        public Object getAmount()
        {
            return amount;
        }

        public void setAmount(Object amount)
        {
            this.amount = amount;
        }

        public BigDecimal getScore()
        {
            return score;
        }

        public void setScore(BigDecimal score)
        {
            this.score = score;
        }

        public String getCreateBy()
        {
            return createBy;
        }

        public void setCreateBy(String createBy)
        {
            this.createBy = createBy;
        }

        public String getUpdateTime()
        {
            return updateTime;
        }

        public void setUpdateTime(String updateTime)
        {
            this.updateTime = updateTime;
        }

        public String getRemark()
        {
            return remark;
        }

        public void setRemark(String remark)
        {
            this.remark = remark;
        }

        public String getParams()
        {
            return params;
        }

        public void setParams(String params)
        {
            this.params = params;
        }

        public String getTransientValue()
        {
            return transientValue;
        }

        public void setTransientValue(String transientValue)
        {
            this.transientValue = transientValue;
        }
    }
}
