package com.cpt202.backend.module9;

import com.cpt202.backend.shared.service.ActionRateLimitService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:rate-limit-test;MODE=MYSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.sql.init.mode=never",
    "app.seed.reset-on-startup=false"
})
@Transactional
class ActionRateLimitServiceIntegrationTest {

    @Autowired
    private ActionRateLimitService actionRateLimitService;

    @Test
    @DisplayName("在限制次数内的操作应正常通过，不抛出异常")
    void shouldAllowActionsWithinLimit() {
        long accountId = 9001L;

        assertThatCode(() -> {
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-a", 3, 60, "Rate limit exceeded");
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-a", 3, 60, "Rate limit exceeded");
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("超过限制次数时应抛出 IllegalArgumentException 并携带自定义消息")
    void shouldBlockActionWhenLimitExceeded() {
        long accountId = 9002L;
        String errorMessage = "Too many requests - blocked";

        assertThatCode(() -> {
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-b", 2, 60, errorMessage);
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-b", 2, 60, errorMessage);
        }).doesNotThrowAnyException();

        assertThatThrownBy(() ->
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-b", 2, 60, errorMessage)
        )
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(errorMessage);
    }

    @Test
    @DisplayName("accountId 为 null 时应跳过限流检查，不抛出任何异常")
    void shouldSkipCheckWhenAccountIdIsNull() {
        assertThatCode(() ->
            actionRateLimitService.assertAllowed(null, "TEST_ACTION", "target-c", 1, 60, "Should not throw")
        ).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("不同 targetKey 应维护独立计数器，互不影响")
    void shouldMaintainSeparateCountersPerTarget() {
        long accountId = 9003L;

        // 耗尽 target-x 的配额（limit=1）
        actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-x", 1, 60, "Blocked");
        assertThatThrownBy(() ->
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-x", 1, 60, "Blocked")
        ).isInstanceOf(IllegalArgumentException.class);

        // target-y 应有独立计数，不受 target-x 影响
        assertThatCode(() ->
            actionRateLimitService.assertAllowed(accountId, "TEST_ACTION", "target-y", 1, 60, "Should not throw")
        ).doesNotThrowAnyException();
    }
}
