package com.cpt202.backend.module8.service;

import com.cpt202.backend.entity.Account;

final class WorkspaceText {

    private WorkspaceText() {
    }

    // 表单里的可选文本统一 trim；空字符串按 null 处理。
    static String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    // 这个类只服务 Workspace，避免到处重复 value == null || value.isBlank()。
    static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // closure 上只存账号引用，给前端展示时再解析成老师/学生/系统名称。
    static String resolveActorName(Account account) {
        if (account == null) {
            return "System";
        }
        if (account.getTeacher() != null && !isBlank(account.getTeacher().getName())) {
            return account.getTeacher().getName();
        }
        if (account.getStudent() != null && !isBlank(account.getStudent().getName())) {
            return account.getStudent().getName();
        }
        return account.getUsername();
    }
}
