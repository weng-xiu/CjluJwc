package com.yu.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * {@link EnumValue} 的枚举码白名单校验器。
 */
public class EnumValueValidator implements ConstraintValidator<EnumValue, String>
{
    private Set<String> allowedCodes;

    @Override
    public void initialize(EnumValue constraint)
    {
        Set<String> allowedNames = new HashSet<>(Arrays.asList(constraint.allowed()));
        Method codeGetter;
        try
        {
            codeGetter = constraint.enumClass().getMethod(constraint.valueMethod());
        }
        catch (NoSuchMethodException e)
        {
            throw new IllegalStateException("状态枚举缺少无参方法 " + constraint.valueMethod(), e);
        }
        Set<String> enumNames = Arrays.stream(constraint.enumClass().getEnumConstants())
                .map(Enum::name).collect(java.util.stream.Collectors.toSet());
        if (!allowedNames.isEmpty() && !enumNames.containsAll(allowedNames))
        {
            throw new IllegalStateException("状态白名单包含不存在的枚举常量：" + allowedNames);
        }
        allowedCodes = new HashSet<>();
        for (Enum<?> item : constraint.enumClass().getEnumConstants())
        {
            if (!allowedNames.isEmpty() && !allowedNames.contains(item.name()))
            {
                continue;
            }
            try
            {
                allowedCodes.add(String.valueOf(codeGetter.invoke(item)));
            }
            catch (ReflectiveOperationException e)
            {
                throw new IllegalStateException("无法读取状态枚举编码 " + item.name(), e);
            }
        }
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context)
    {
        return value == null || allowedCodes.contains(value);
    }
}
