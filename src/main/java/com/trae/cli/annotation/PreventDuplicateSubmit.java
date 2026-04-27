package com.trae.cli.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface PreventDuplicateSubmit {

    int interval() default 1000;

    String message() default "请勿重复提交，请稍后再试";

    KeyType keyType() default KeyType.DEFAULT;

    enum KeyType {
        DEFAULT,
        IP,
        USER,
        IP_AND_USER
    }
}
