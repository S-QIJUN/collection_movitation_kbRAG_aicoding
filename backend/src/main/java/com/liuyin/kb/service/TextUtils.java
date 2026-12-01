package com.liuyin.kb.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

import com.liuyin.kb.exception.ApiException;

final class TextUtils {

    private TextUtils() {
    }

    static String required(String value, String fieldName, int maxCodePoints) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("VALIDATION_ERROR", fieldName + "不能为空");
        }
        String cleaned = value.strip();
        if (codePointLength(cleaned) > maxCodePoints) {
            throw ApiException.badRequest("VALIDATION_ERROR",
                    fieldName + "不能超过 " + maxCodePoints + " 个字符");
        }
        return cleaned;
    }

    static String optional(String value, int maxCodePoints) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String cleaned = value.strip();
        if (codePointLength(cleaned) > maxCodePoints) {
            throw ApiException.badRequest("VALIDATION_ERROR",
                    "简介不能超过 " + maxCodePoints + " 个字符");
        }
        return cleaned;
    }

    static String normalizeWhySaved(String value) {
        String cleaned = required(value, "收藏动机", 50)
                .replaceAll("\\s+", " ")
                .strip();
        if (cleaned.isBlank()) {
            throw ApiException.badRequest("VALIDATION_ERROR", "收藏动机不能为空");
        }
        return cleaned;
    }

    static String normalizeUrl(String value) {
        String cleaned = required(value, "链接", 2048);
        try {
            URI uri = new URI(cleaned);
            String scheme = uri.getScheme();
            if (scheme == null || uri.getHost() == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                throw new URISyntaxException(cleaned, "仅支持 http/https 链接");
            }
            return cleaned;
        } catch (URISyntaxException exception) {
            throw ApiException.badRequest("INVALID_URL", "链接格式不正确，请使用 http 或 https 地址");
        }
    }

    static String truncate(String value, int maxCodePoints) {
        if (value == null) {
            return "";
        }
        if (codePointLength(value) <= maxCodePoints) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, maxCodePoints - 1)) + "…";
    }

    static int codePointLength(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }

    static String cleanAiText(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replaceAll("[\\r\\n]+", " ")
                .replaceAll("^[\\s\"'“”‘’《》]+", "")
                .replaceAll("[\\s\"'“”‘’]+$", "")
                .strip();
    }

    static String fieldKey(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
