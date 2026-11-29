package com.yu.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字符串状态码白名单校验。
 *
 * <p>枚举需提供无参 code getter；未指定 allowed 时接受全部枚举值，
 * 指定 allowed 时仅接受列出的枚举常量名，避免把删除态等内部状态暴露给接口。</p>
 */
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT })
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EnumValueValidator.class)
public @interface EnumValue
{
    Class<? extends Enum<?>> enumClass();

    String valueMethod() default "getCode";

    String[] allowed() default {};

    String message() default "取值不在允许的状态白名单内";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
