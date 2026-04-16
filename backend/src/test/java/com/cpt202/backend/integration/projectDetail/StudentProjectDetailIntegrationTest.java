package com.cpt202.backend.integration.projectDetail;

import com.cpt202.backend.dto.flow.ProjectDetailResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * [工作流样板] 学生项目详情页集成测试
 * 对应页面: StudentProjectDetailView.vue
 * 对应契约: ProjectDetailResponse.java
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Tag("Feature:ProjectDetail")
class StudentProjectDetailIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    @DisplayName("场景 1: 成功获取项目详情（包含海报）")
    void shouldReturnFullProjectDetailWhenProjectExists() {
        // GIVEN: 假设存在一个编号为 P001 的项目 (这里通常依赖数据库初始化或 Mock)
        String projectCode = "P001";
        
        // WHEN: 调用学生查询详情接口
        ResponseEntity<ProjectDetailResponse> response = restTemplate
            .getForEntity("/api/flow/student/projects/" + projectCode, ProjectDetailResponse.class);

        // THEN: 验证基础响应
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        
        ProjectDetailResponse detail = response.getBody();
        assertThat(detail).isNotNull();
        assertThat(detail.projectCode()).isEqualTo(projectCode);
        
        // THEN: 验证关键业务字段 (海报、导师、技能清单)
        assertThat(detail.teacher()).isNotNull();
        assertThat(detail.requiredSkills()).isNotEmpty();
    }

    @Test
    @DisplayName("场景 2: 获取项目详情时海报缺失 (空状态处理校验)")
    void shouldReturnDetailWithoutPosterWhenPosterNotUploaded() {
        // GIVEN: 假设 P002 尚未上传海报
        String projectCode = "P002";

        // WHEN
        ResponseEntity<ProjectDetailResponse> response = restTemplate
            .getForEntity("/api/flow/student/projects/" + projectCode, ProjectDetailResponse.class);

        // THEN: 接口应正常工作，但 posterUrl 应为空
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().posterUrl()).isNull();
    }

    @Test
    @DisplayName("场景 3: 访问非存在项目 (报错契约校验)")
    void shouldReturn404WhenProjectNotFound() {
        String nonExistentCode = "999-NOT-FOUND";

        ResponseEntity<String> response = restTemplate
            .getForEntity("/api/flow/student/projects/" + nonExistentCode, String.class);

        // THEN: 应符合 RESTful 规范返回 404
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
