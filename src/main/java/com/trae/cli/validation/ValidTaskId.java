package com.trae.cli.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = TaskIdValidator.class)
@Target({ElementType.PARAMETER, ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTaskId {
    String message() default "任务ID格式无效，必须为正整数";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
