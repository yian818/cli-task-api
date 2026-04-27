package com.trae.cli.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TaskIdValidator implements ConstraintValidator<ValidTaskId, Long> {

    @Override
    public void initialize(ValidTaskId constraintAnnotation) {
    }

    @Override
    public boolean isValid(Long id, ConstraintValidatorContext context) {
        if (id == null) {
            return false;
        }
        return id > 0;
    }
}
