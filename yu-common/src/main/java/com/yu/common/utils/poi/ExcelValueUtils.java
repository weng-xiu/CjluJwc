package com.yu.common.utils.poi;

import java.lang.reflect.Field;

import com.yu.common.annotation.Excel;
import com.yu.common.utils.text.StringUtils;

/**
 * Excel 导出取值工具（A-9：从 {@link ExcelUtil} 拆出的属性读取逻辑）。
 *
 * <p>支持 {@code @Excel(targetAttr = "a.b")} 的多级属性读取。</p>
 *
 * @author yu
 */
final class ExcelValueUtils
{
    private ExcelValueUtils()
    {
    }

    /**
     * 读取字段（含 targetAttr 多级路径）的值。
     */
    static Object getTargetValue(Object vo, Field field, Excel excel) throws Exception
    {
        field.setAccessible(true);
        Object o = field.get(vo);
        if (StringUtils.isNotEmpty(excel.targetAttr()))
        {
            String target = excel.targetAttr();
            if (target.contains("."))
            {
                String[] targets = target.split("[.]");
                for (String name : targets)
                {
                    o = getValue(o, name);
                }
            }
            else
            {
                o = getValue(o, target);
            }
        }
        return o;
    }

    private static Object getValue(Object o, String name) throws Exception
    {
        if (StringUtils.isNotNull(o) && StringUtils.isNotEmpty(name))
        {
            Class<?> clazz = o.getClass();
            Field field = clazz.getDeclaredField(name);
            field.setAccessible(true);
            o = field.get(o);
        }
        return o;
    }
}
