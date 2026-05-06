package com.cpt202.backend.module8.service;

import com.cpt202.backend.dto.Result;
import com.cpt202.backend.entity.Account;
import com.cpt202.backend.entity.Project;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WorkspaceFileStorageService {

    // 只负责 poster 文件落盘，不决定业务状态。
    public Result<WorkspacePosterFile> storePoster(Account account, Project project, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.failure(400, "Please select a file");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            return Result.failure(400, "File size exceeds 5MB limit");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String safeProjectCode = sanitizePathSegment(project.getProjectCode());
        String safeName = "poster_"
            + account.getAccountId()
            + "_"
            + UUID.randomUUID()
            + resolveUploadExtension(originalName);

        try {
            Path uploadDir = Paths.get("uploads", "workspace", safeProjectCode);
            Files.createDirectories(uploadDir);
            Path targetPath = uploadDir.resolve(safeName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return Result.success(
                "Workspace poster stored",
                new WorkspacePosterFile("/uploads/workspace/" + safeProjectCode + "/" + safeName, originalName)
            );
        } catch (IOException exception) {
            return Result.failure(500, "Workspace poster upload failed");
        }
    }

    // 只保留浏览器上传文件名的最后一段，防止带入本地路径。
    private String sanitizeOriginalFilename(String originalFilename) {
        if (WorkspaceText.isBlank(originalFilename)) {
            return "workspace-artifact";
        }
        String normalized = originalFilename.replace("\\", "/");
        String filename = normalized.substring(normalized.lastIndexOf("/") + 1).trim();
        return filename.isBlank() ? "workspace-artifact" : filename;
    }

    // projectCode 会出现在上传目录里，目录名只允许安全字符。
    private String sanitizePathSegment(String value) {
        if (WorkspaceText.isBlank(value)) {
            return "workspace";
        }
        String sanitized = value.replaceAll("[^A-Za-z0-9._-]", "_");
        return sanitized.isBlank() ? "workspace" : sanitized;
    }

    // 扩展名只做保守保留，异常或太长的扩展名统一落成 .bin。
    private String resolveUploadExtension(String originalName) {
        if (WorkspaceText.isBlank(originalName)) {
            return ".bin";
        }
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalName.length() - 1) {
            return ".bin";
        }
        String extension = originalName.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (extension.length() > 12 || !extension.matches("\\.[a-z0-9]+")) {
            return ".bin";
        }
        return extension;
    }
}
