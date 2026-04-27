package com.trae.cli.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trae.cli.annotation.PreventDuplicateSubmit;
import com.trae.cli.cache.RequestCacheService;
import com.trae.cli.exception.DuplicateSubmitException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DuplicateSubmitInterceptor implements HandlerInterceptor {

    private final RequestCacheService requestCacheService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (handler instanceof HandlerMethod handlerMethod) {
            PreventDuplicateSubmit annotation = handlerMethod.getMethodAnnotation(PreventDuplicateSubmit.class);

            if (annotation != null) {
                String key = generateRequestKey(request, annotation);
                int interval = annotation.interval();
                String message = annotation.message();

                if (requestCacheService.isDuplicateRequest(key, interval)) {
                    log.warn("重复提交拦截: 接口={}, 间隔={}ms", request.getRequestURI(), interval);
                    throw new DuplicateSubmitException(message);
                }
            }
        }
        return true;
    }

    private String generateRequestKey(HttpServletRequest request, PreventDuplicateSubmit annotation) {
        StringBuilder keyBuilder = new StringBuilder();

        keyBuilder.append(request.getMethod()).append(":");
        keyBuilder.append(request.getRequestURI()).append(":");

        switch (annotation.keyType()) {
            case IP -> keyBuilder.append(getClientIp(request)).append(":");
            case USER -> keyBuilder.append(getCurrentUser(request)).append(":");
            case IP_AND_USER -> {
                keyBuilder.append(getClientIp(request)).append(":");
                keyBuilder.append(getCurrentUser(request)).append(":");
            }
        }

        String requestBody = getRequestBody(request);
        if (requestBody != null && !requestBody.isEmpty()) {
            try {
                Object parsed = objectMapper.readValue(requestBody, Object.class);
                String normalizedBody = objectMapper.writeValueAsString(sortObject(parsed));
                keyBuilder.append(hashString(normalizedBody));
            } catch (Exception e) {
                keyBuilder.append(hashString(requestBody));
            }
        }

        String parameterHash = hashString(request.getParameterMap().toString());
        keyBuilder.append(":").append(parameterHash);

        return keyBuilder.toString();
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip.split(",")[0].trim();
    }

    private String getCurrentUser(HttpServletRequest request) {
        String user = request.getHeader("X-User-Id");
        if (user == null || user.isEmpty()) {
            user = request.getHeader("Authorization");
            if (user == null) {
                user = "anonymous";
            }
        }
        return user;
    }

    private String getRequestBody(HttpServletRequest request) {
        try {
            StringBuilder stringBuilder = new StringBuilder();
            BufferedReader bufferedReader = request.getReader();
            char[] charBuffer = new char[128];
            int bytesRead;
            while ((bytesRead = bufferedReader.read(charBuffer)) != -1) {
                stringBuilder.append(charBuffer, 0, bytesRead);
            }
            return stringBuilder.toString();
        } catch (Exception e) {
            log.debug("无法读取请求体: {}", e.getMessage());
            return "";
        }
    }

    @SuppressWarnings("unchecked")
    private Object sortObject(Object obj) {
        if (obj instanceof Map<?, ?> map) {
            Map<String, Object> sorted = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                sorted.put(String.valueOf(entry.getKey()), sortObject(entry.getValue()));
            }
            return sorted;
        } else if (obj instanceof Iterable<?> iterable) {
            return iterable.stream().map(this::sortObject).toList();
        }
        return obj;
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString().substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(input.hashCode());
        }
    }
}
