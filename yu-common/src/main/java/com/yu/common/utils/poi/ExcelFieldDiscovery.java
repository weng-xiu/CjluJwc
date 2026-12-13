package com.yu.common.utils.poi;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.Type;
import com.yu.common.annotation.Excels;
import com.yu.common.utils.text.StringUtils;

/**
 * Excel 字段发现与子列表元数据工具（A-9：从 {@link ExcelUtil} 拆出的字段解析逻辑）。
 *
 * @author yu
 */
final class ExcelFieldDiscovery
{
    private static final Logger log = LoggerFactory.getLogger(ExcelFieldDiscovery.class);

    private ExcelFieldDiscovery()
    {
    }

    /**
     * 按类型/包含/排除规则扫描实体字段。
     *
     * @param clazz 实体类型
     * @param type 导入或导出
     * @param includeFields 仅包含字段
     * @param excludeFields 排除字段
     * @param <T> 实体类型
     * @return 字段与子列表元数据
     */
    static <T> Result discover(Class<T> clazz, Type type, String[] includeFields, String[] excludeFields)
    {
        List<Object[]> fields = new ArrayList<Object[]>();
        Map<String, Method> subMethods = new HashMap<>();
        Map<String, List<Field>> subFieldsMap = new HashMap<>();
        List<Field> tempFields = new ArrayList<>();
        tempFields.addAll(Arrays.asList(clazz.getSuperclass().getDeclaredFields()));
        tempFields.addAll(Arrays.asList(clazz.getDeclaredFields()));
        if (StringUtils.isNotEmpty(includeFields))
        {
            for (Field field : tempFields)
            {
                if (ArrayUtils.contains(includeFields, field.getName()) || field.isAnnotationPresent(Excels.class))
                {
                    addField(fields, subMethods, subFieldsMap, clazz, type, includeFields, excludeFields, field);
                }
            }
        }
        else if (StringUtils.isNotEmpty(excludeFields))
        {
            for (Field field : tempFields)
            {
                if (!ArrayUtils.contains(excludeFields, field.getName()))
                {
                    addField(fields, subMethods, subFieldsMap, clazz, type, includeFields, excludeFields, field);
                }
            }
        }
        else
        {
            for (Field field : tempFields)
            {
                addField(fields, subMethods, subFieldsMap, clazz, type, includeFields, excludeFields, field);
            }
        }
        return new Result(fields, subMethods, subFieldsMap);
    }

    private static void addField(List<Object[]> fields, Map<String, Method> subMethods,
            Map<String, List<Field>> subFieldsMap, Class<?> clazz, Type type, String[] includeFields,
            String[] excludeFields, Field field)
    {
        // 单注解
        if (field.isAnnotationPresent(Excel.class))
        {
            Excel attr = field.getAnnotation(Excel.class);
            if (attr != null && (attr.type() == Type.ALL || attr.type() == type))
            {
                fields.add(new Object[] { field, attr });
            }
            if (Collection.class.isAssignableFrom(field.getType()))
            {
                String fieldName = field.getName();
                subMethods.put(fieldName, getSubMethod(fieldName, clazz));
                ParameterizedType pt = (ParameterizedType) field.getGenericType();
                Class<?> subClass = (Class<?>) pt.getActualTypeArguments()[0];
                subFieldsMap.put(fieldName, FieldUtils.getFieldsListWithAnnotation(subClass, Excel.class));
            }
        }

        // 多注解
        if (field.isAnnotationPresent(Excels.class))
        {
            Excels attrs = field.getAnnotation(Excels.class);
            Excel[] excels = attrs.value();
            for (Excel attr : excels)
            {
                if (StringUtils.isNotEmpty(includeFields))
                {
                    if (ArrayUtils.contains(includeFields, field.getName() + "." + attr.targetAttr())
                            && (attr != null && (attr.type() == Type.ALL || attr.type() == type)))
                    {
                        fields.add(new Object[] { field, attr });
                    }
                }
                else
                {
                    if (!ArrayUtils.contains(excludeFields, field.getName() + "." + attr.targetAttr())
                            && (attr != null && (attr.type() == Type.ALL || attr.type() == type)))
                    {
                        fields.add(new Object[] { field, attr });
                    }
                }
            }
        }
    }

    /**
     * 根据注解获取最大行高。
     */
    static short maxRowHeight(List<Object[]> fields)
    {
        double maxHeight = 0;
        for (Object[] os : fields)
        {
            Excel excel = (Excel) os[1];
            maxHeight = Math.max(maxHeight, excel.height());
        }
        return (short) (maxHeight * 20);
    }

    /** 是否有对象的子列表。 */
    static boolean isSubList(Map<String, List<Field>> subFieldsMap)
    {
        return !StringUtils.isEmpty(subFieldsMap);
    }

    /** 获取集合的值。 */
    static int getListCellValue(Map<String, Method> subMethods, Object obj)
    {
        Collection<?> value;
        int max = 0;
        try
        {
            for (String s : subMethods.keySet())
            {
                value = (Collection<?>) subMethods.get(s).invoke(obj);
                if (value.size() > max)
                {
                    max = value.size();
                }
            }
        }
        catch (Exception e)
        {
            log.warn("读取 Excel 子列表失败 object={}", obj == null ? null : obj.getClass().getName(), e);
            return 0;
        }
        return max;
    }

    /**
     * 获取对象的子列表方法。
     */
    static Method getSubMethod(String name, Class<?> pojoClass)
    {
        StringBuffer getMethodName = new StringBuffer("get");
        getMethodName.append(name.substring(0, 1).toUpperCase());
        getMethodName.append(name.substring(1));
        Method method = null;
        try
        {
            method = pojoClass.getMethod(getMethodName.toString(), new Class[] {});
        }
        catch (Exception e)
        {
            log.error("获取对象异常{}", e.getMessage());
        }
        return method;
    }

    /** 字段发现结果。 */
    static final class Result
    {
        private final List<Object[]> fields;
        private final Map<String, Method> subMethods;
        private final Map<String, List<Field>> subFieldsMap;

        private Result(List<Object[]> fields, Map<String, Method> subMethods,
                Map<String, List<Field>> subFieldsMap)
        {
            this.fields = fields;
            this.subMethods = subMethods;
            this.subFieldsMap = subFieldsMap;
        }

        List<Object[]> getFields()
        {
            return fields;
        }

        Map<String, Method> getSubMethods()
        {
            return subMethods;
        }

        Map<String, List<Field>> getSubFieldsMap()
        {
            return subFieldsMap;
        }
    }
}
