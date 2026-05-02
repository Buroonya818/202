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

    private static final String LEGACY_ID_PREFIX = "legacy-";

    private ResumeMetadataUtils() {
    }

    public static List<Map<String, Object>> normalize(List<Map<String, Object>> metadata, List<String> links) {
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
                    knownUrls.add(url);
                    copy.putIfAbsent("resumeId", legacyResumeId(url));
                    copy.putIfAbsent("name", filenameFromUrl(url));
                }
                if (Boolean.TRUE.equals(copy.get("isDefault"))) {
                    hasDefault = true;
                }
                normalized.add(copy);
            }
        }

        if (links != null) {
            for (String url : links) {
                if (url == null || url.isBlank() || knownUrls.contains(url)) {
                    continue;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("resumeId", legacyResumeId(url));
                item.put("name", filenameFromUrl(url));
                item.put("url", url);
                item.put("uploadedAt", null);
                item.put("size", null);
                item.put("isDefault", !hasDefault && normalized.isEmpty());
                normalized.add(item);
                knownUrls.add(url);
                if (Boolean.TRUE.equals(item.get("isDefault"))) {
                    hasDefault = true;
                }
            }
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
        Object url = item.get("url");
        return url instanceof String urlText && resumeId.equals(legacyResumeId(urlText));
    }

    public static String legacyResumeId(String url) {
        return LEGACY_ID_PREFIX + UUID.nameUUIDFromBytes(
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
