package com.trae.cli.exception;

import com.trae.cli.common.Result;
import com.trae.cli.entity.TaskStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<Result<Object>> handleTaskNotFoundException(TaskNotFoundException ex) {
        log.warn("任务不存在异常: {}", ex.getMessage());
        Result<Object> result = Result.error(404, ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
    }

    @ExceptionHandler(PermissionDeniedException.class)
    public ResponseEntity<Result<Object>> handlePermissionDeniedException(PermissionDeniedException ex) {
        log.warn("权限被拒绝: {}", ex.getMessage());
        Result<Object> result = Result.error(403, ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(result);
    }

    @ExceptionHandler(DuplicateSubmitException.class)
    public ResponseEntity<Result<Object>> handleDuplicateSubmitException(DuplicateSubmitException ex) {
        log.warn("重复提交异常: {}", ex.getMessage());
        Result<Object> result = Result.error(429, ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(result);
    }

    @ExceptionHandler(DuplicateTaskException.class)
    public ResponseEntity<Result<Map<String, Object>>> handleDuplicateTaskException(DuplicateTaskException ex) {
        log.warn("重复任务异常: 字段={}, 值={}", ex.getDuplicateField(), ex.getDuplicateValue());

        Map<String, Object> errorDetails = new HashMap<>();
        errorDetails.put("field", ex.getDuplicateField());
        errorDetails.put("value", ex.getDuplicateValue());

        Result<Map<String, Object>> result = Result.<Map<String, Object>>builder()
                .code(409)
                .message(ex.getMessage())
                .data(errorDetails)
                .timestamp(java.time.LocalDateTime.now())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(result);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Map<String, String>>> handleValidationException(MethodArgumentNotValidException ex) {
        log.warn("参数校验失败: {}", ex.getMessage());
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        Result<Map<String, String>> result = Result.<Map<String, String>>builder()
                .code(400)
                .message("参数校验失败")
                .data(errors)
                .timestamp(java.time.LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Map<String, String>>> handleBindException(BindException ex) {
        log.warn("参数绑定失败: {}", ex.getMessage());
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        Result<Map<String, String>> result = Result.<Map<String, String>>builder()
                .code(400)
                .message("参数绑定失败")
                .data(errors)
                .timestamp(java.time.LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Map<String, String>>> handleConstraintViolationException(ConstraintViolationException ex) {
        log.warn("约束校验失败: {}", ex.getMessage());
        Set<ConstraintViolation<?>> violations = ex.getConstraintViolations();
        Map<String, String> errors = violations.stream()
                .collect(Collectors.toMap(
                        violation -> {
                            String path = violation.getPropertyPath().toString();
                            return path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
                        },
                        ConstraintViolation::getMessage,
                        (existing, replacement) -> existing
                ));

        Result<Map<String, String>> result = Result.<Map<String, String>>builder()
                .code(400)
                .message("参数校验失败")
                .data(errors)
                .timestamp(java.time.LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Object>> handleTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        log.warn("参数类型不匹配: {}", ex.getMessage());
        String parameterName = ex.getName();
        Class<?> requiredType = ex.getRequiredType();
        Object value = ex.getValue();

        String message;
        if (requiredType == Long.class || requiredType == long.class) {
            if ("id".equals(parameterName)) {
                message = "任务ID格式无效，必须为正整数，当前值: " + value;
            } else {
                message = "参数 '" + parameterName + "' 格式无效，必须为整数，当前值: " + value;
            }
        } else if (requiredType != null && requiredType.isEnum()) {
            String validValues = Arrays.stream(requiredType.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            message = "参数 '" + parameterName + "' 值无效，有效值为: " + validValues + "，当前值: " + value;
        } else {
            message = "参数 '" + parameterName + "' 类型不匹配";
        }

        Result<Object> result = Result.error(400, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(ConversionFailedException.class)
    public ResponseEntity<Result<Object>> handleConversionFailedException(ConversionFailedException ex) {
        log.warn("类型转换失败: {}", ex.getMessage());

        String message;
        if (ex.getTargetType() != null && ex.getTargetType().getType() instanceof Class<?> targetClass) {
            if (targetClass.isEnum()) {
                String validValues = Arrays.stream(targetClass.getEnumConstants())
                        .map(Object::toString)
                        .collect(Collectors.joining(", "));
                message = "枚举值无效，有效值为: " + validValues + "，当前值: " + ex.getValue();
            } else {
                message = "类型转换失败: " + ex.getMessage();
            }
        } else {
            message = "参数格式无效: " + ex.getMessage();
        }

        Result<Object> result = Result.error(400, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Object>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败: {}", ex.getMessage());
        Throwable cause = ex.getMostSpecificCause();
        String message;

        if (cause instanceof ConversionFailedException cfe) {
            if (cfe.getTargetType() != null && cfe.getTargetType().getType() instanceof Class<?> targetClass) {
                if (targetClass.isEnum()) {
                    String validValues = Arrays.stream(targetClass.getEnumConstants())
                            .map(Object::toString)
                            .collect(Collectors.joining(", "));
                    message = "枚举值无效，有效值为: " + validValues;
                } else {
                    message = "请求体格式错误: " + cfe.getMessage();
                }
            } else {
                message = "请求体格式错误: " + cause.getMessage();
            }
        } else {
            message = "请求体格式错误，请检查JSON格式";
        }

        Result<Object> result = Result.error(400, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<Object>> handleMissingParameterException(MissingServletRequestParameterException ex) {
        log.warn("缺少必需参数: {}", ex.getMessage());
        String message = "缺少必需参数: " + ex.getParameterName();
        Result<Object> result = Result.error(400, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(MissingPathVariableException.class)
    public ResponseEntity<Result<Object>> handleMissingPathVariableException(MissingPathVariableException ex) {
        log.warn("缺少路径变量: {}", ex.getMessage());
        String message = "缺少必需的路径变量: " + ex.getVariableName();
        Result<Object> result = Result.error(400, message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Result<Object>> handleIllegalArgumentException(IllegalArgumentException ex) {
        log.warn("非法参数: {}", ex.getMessage());
        Result<Object> result = Result.error(400, ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<Object>> handleMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        log.warn("不支持的HTTP方法: {}", ex.getMessage());
        String message = "不支持的HTTP方法: " + ex.getMethod();
        if (ex.getSupportedHttpMethods() != null) {
            message += "，支持的方法: " + String.join(", ",
                    ex.getSupportedHttpMethods().stream().map(m -> m.name()).toList());
        }
        Result<Object> result = Result.error(405, message);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(result);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Result<Object>> handleMediaTypeNotSupportedException(HttpMediaTypeNotSupportedException ex) {
        log.warn("不支持的媒体类型: {}", ex.getMessage());
        String message = "不支持的媒体类型: " + ex.getContentType();
        Result<Object> result = Result.error(415, message);
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(result);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Result<Object>> handleMediaTypeNotAcceptableException(HttpMediaTypeNotAcceptableException ex) {
        log.warn("不可接受的媒体类型: {}", ex.getMessage());
        String message = "无法生成可接受的响应格式";
        Result<Object> result = Result.error(406, message);
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).body(result);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<Result<Object>> handleNoHandlerFoundException(NoHandlerFoundException ex) {
        log.warn("请求路径不存在: {}", ex.getRequestURL());
        String message = "请求路径不存在: " + ex.getHttpMethod() + " " + ex.getRequestURL();
        Result<Object> result = Result.error(404, message);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Object>> handleGenericException(Exception ex) {
        log.error("未处理的异常: ", ex);
        Result<Object> result = Result.error(500, "服务器内部错误，请稍后重试");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
    }
}
