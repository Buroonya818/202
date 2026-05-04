package com.cpt202.backend.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class ResumeMetadataUtils {

    private ResumeMetadataUtils() {
    }

    public static List<Map<String, Object>> normalize(List<Map<String, Object>> metadata) {
        List<Map<String, Object>> normalized = new ArrayList<>();
        Set<String> knownUrls = new HashSet<>();
        boolean hasDefault = false;

        if (metadata != null) {
            for (Map<String, Object> item : metadata) {
                if (item == null) {
                    continue;
                }
                Map<String, Object> copy = new LinkedHashMap<>(item);
                Object urlValue = copy.get("url");
                if (urlValue instanceof String url && !url.isBlank()) {
                    if (knownUrls.contains(url)) {
                        continue;
                    }
                    knownUrls.add(url);
                    copy.putIfAbsent("resumeId", resumeIdForUrl(url));
                    copy.putIfAbsent("name", filenameFromUrl(url));
                } else {
                    continue;
                }
                if (Boolean.TRUE.equals(copy.get("isDefault"))) {
                    hasDefault = true;
                }
                normalized.add(copy);
            }
        }

        if (!hasDefault && !normalized.isEmpty()) {
            normalized.getFirst().put("isDefault", true);
        }

        return normalized;
    }

    public static boolean matchesResumeId(Map<String, Object> item, String resumeId) {
        if (item == null || resumeId == null) {
            return false;
        }
        Object itemResumeId = item.get("resumeId");
        if (resumeId.equals(itemResumeId)) {
            return true;
        }
        return false;
    }

    private static String resumeIdForUrl(String url) {
        return "metadata-" + UUID.nameUUIDFromBytes(
            Objects.toString(url, "").getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String filenameFromUrl(String url) {
        String candidate = url;
        try {
            URI uri = new URI(url);
            if (uri.getPath() != null && !uri.getPath().isBlank()) {
                candidate = uri.getPath();
            }
        } catch (URISyntaxException ignored) {
            // Fall back to string parsing for stored legacy values that are not valid URIs.
        }

        int queryIndex = candidate.indexOf('?');
        if (queryIndex >= 0) {
            candidate = candidate.substring(0, queryIndex);
        }
        int slashIndex = candidate.lastIndexOf('/');
        String filename = slashIndex >= 0 ? candidate.substring(slashIndex + 1) : candidate;
        return filename.isBlank() ? "resume.pdf" : filename;
    }
}
