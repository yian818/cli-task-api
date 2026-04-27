package com.trae.cli.exception;

public class DuplicateTaskException extends RuntimeException {
    private final String duplicateField;
    private final String duplicateValue;

    public DuplicateTaskException(String message, String duplicateField, String duplicateValue) {
        super(message);
        this.duplicateField = duplicateField;
        this.duplicateValue = duplicateValue;
    }

    public String getDuplicateField() {
        return duplicateField;
    }

    public String getDuplicateValue() {
        return duplicateValue;
    }
}
