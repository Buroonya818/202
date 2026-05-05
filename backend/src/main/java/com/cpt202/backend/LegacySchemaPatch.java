package com.cpt202.backend;

import jakarta.annotation.PostConstruct;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LegacySchemaPatch {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaPatch.class);

    private final JdbcTemplate jdbcTemplate;

    public LegacySchemaPatch(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @PostConstruct
    public void patchLegacySchema() {
        applyIfMissing("ACCOUNT", "PASSWORD_HINT_KEYWORD", "alter table account add column password_hint_keyword varchar(255)");
        applyIfMissing("ACCOUNT", "FAILED_LOGIN_ATTEMPTS", "alter table account add column failed_login_attempts integer default 0");
        jdbcTemplate.execute("update account set failed_login_attempts = 0 where failed_login_attempts is null");
        applySilently("alter table account alter column email drop not null", "Ensured ACCOUNT.EMAIL allows null");

        applyIfMissing("APPLICATION", "APPLICATION_ROUND", "alter table application add column application_round varchar(20)");
        backfillApplicationRound();
        applySilently("update application set application_round = 'NORMAL' where application_round is null", "Ensured APPLICATION.APPLICATION_ROUND has defaults");
        applySilently("alter table application alter column application_round set not null", "Ensured APPLICATION.APPLICATION_ROUND is not null");
        ensureApplicationSubmissionTable();
        backfillApplicationSubmission();
        ensureApplicationInterviewTable();
        backfillApplicationInterview();
        ensureApplicationOfferTable();
        backfillApplicationOffer();
        ensureApplicationWithdrawalTable();
        backfillApplicationWithdrawal();
        dropConstraintIfExists("APPLICATION", "UK_APPLICATION_STUDENT_PROJECT", "alter table application drop constraint uk_application_student_project");

        applyIfMissing("SYSTEM_POLICY_SETTINGS", "STUDENT_POPULATION_TARGET", "alter table system_policy_settings add column student_population_target integer default 4000");
        jdbcTemplate.execute("update system_policy_settings set student_population_target = 4000 where student_population_target is null");

        applyIfMissing("PROJECT_QUESTION", "HIDDEN", "alter table project_question add column hidden boolean default false");
        jdbcTemplate.execute("update project_question set hidden = false where hidden is null");
        applySilently("alter table project_question alter column hidden set not null", "Ensured PROJECT_QUESTION.HIDDEN is not null");

        applyIfMissing("PROJECT_CLOSURE", "POSTER_PUBLICATION_STATE", "alter table project_closure add column poster_publication_state varchar(20)");
        backfillProjectClosurePublicationState();
        applySilently("update project_closure set poster_publication_state = 'UNDECIDED' where poster_publication_state is null", "Ensured PROJECT_CLOSURE.POSTER_PUBLICATION_STATE has defaults");
        applySilently("alter table project_closure alter column poster_publication_state set not null", "Ensured PROJECT_CLOSURE.POSTER_PUBLICATION_STATE is not null");

        backfillProjectShowcaseProfile();

        dropColumnIfExists("PROJECT_CLOSURE", "FINAL_WORK_ARTIFACT_ID", "alter table project_closure drop column final_work_artifact_id");
        dropColumnIfExists("PROJECT_CLOSURE", "FINAL_POSTER_ARTIFACT_ID", "alter table project_closure drop column final_poster_artifact_id");
        dropColumnIfExists("PROJECT_CLOSURE", "TEACHER_SURVEY", "alter table project_closure drop column teacher_survey");
        dropColumnIfExists("PROJECT_CLOSURE", "POSTER_PUBLISH_DECISION", "alter table project_closure drop column poster_publish_decision");
        dropColumnIfExists("PROJECT_CLOSURE", "POSTER_PUBLISHED", "alter table project_closure drop column poster_published");
        dropColumnIfExists("PROJECT", "FINAL_OUTCOME_PDF", "alter table project drop column final_outcome_pdf");
        dropColumnIfExists("PROJECT", "POSTER_URL", "alter table project drop column poster_url");
        dropColumnIfExists("PROJECT", "ACADEMIC_YEAR", "alter table project drop column academic_year");
        dropColumnIfExists("PROJECT", "LIKES_COUNT", "alter table project drop column likes_count");
        dropColumnIfExists("PROJECT", "IS_EXCELLENT", "alter table project drop column is_excellent");
        dropColumnIfExists("PROJECT", "DELEGATED_REVIEWER_ACCOUNT_ID", "alter table project drop column delegated_reviewer_account_id");
        dropTableIfExists("PROJECT_ARTIFACT", "drop table project_artifact");
        dropColumnIfExists("APPLICATION", "SPECIAL_APPROVAL", "alter table application drop column special_approval");
        dropColumnIfExists("APPLICATION", "SPECIAL_REQUEST_ID", "alter table application drop column special_request_id");
        dropColumnIfExists("APPLICATION", "SELECTED_RESUME_REF", "alter table application drop column selected_resume_ref");
        dropColumnIfExists("APPLICATION", "MOTIVATION", "alter table application drop column motivation");
        dropColumnIfExists("APPLICATION", "WAITING_RANK", "alter table application drop column waiting_rank");
        dropColumnIfExists("APPLICATION", "SECOND_ROUND_APPLICATION", "alter table application drop column second_round_application");
        dropColumnIfExists("APPLICATION", "COVER_LETTER", "alter table application drop column cover_letter");
        dropColumnIfExists("APPLICATION", "SELECTED_RESUME_URL", "alter table application drop column selected_resume_url");
        dropColumnIfExists("APPLICATION", "SELECTED_RESUME_LABEL", "alter table application drop column selected_resume_label");
        dropColumnIfExists("APPLICATION", "IS_GROUP_LEADER_REQUEST", "alter table application drop column is_group_leader_request");
        dropColumnIfExists("APPLICATION", "ASSIGNED_ROLE", "alter table application drop column assigned_role");
        dropColumnIfExists("APPLICATION", "INTERVIEW_SLOTS", "alter table application drop column interview_slots");
        dropColumnIfExists("APPLICATION", "SELECTED_INTERVIEW_SLOT", "alter table application drop column selected_interview_slot");
        dropColumnIfExists("APPLICATION", "INTERVIEW_ACCEPTED", "alter table application drop column interview_accepted");
        dropColumnIfExists("APPLICATION", "INTERVIEW_MODE", "alter table application drop column interview_mode");
        dropColumnIfExists("APPLICATION", "INTERVIEW_LOCATION_OR_LINK", "alter table application drop column interview_location_or_link");
        dropColumnIfExists("APPLICATION", "OFFER_EXPIRE_AT", "alter table application drop column offer_expire_at");
        dropColumnIfExists("APPLICATION", "WITHDRAWN_AT", "alter table application drop column withdrawn_at");
        dropColumnIfExists("APPLICATION", "NOTE", "alter table application drop column note");
        dropColumnIfExists("TEACHER", "EMAIL", "alter table teacher drop column email");
        dropColumnIfExists("TEACHER", "PHONE", "alter table teacher drop column phone");
        dropColumnIfExists("STUDENT", "RESUME_LINKS", "alter table student drop column resume_links");
        dropTableIfExists("QA_POST", "drop table qa_post");
        dropTableIfExists("SPECIAL_PROJECT_REQUEST", "drop table special_project_request");
    }

    private void applyIfMissing(String tableName, String columnName, String sql) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.columns where upper(table_name) = ? and upper(column_name) = ?",
            Integer.class,
            tableName,
            columnName
        );
        if (count == null || count == 0) {
            jdbcTemplate.execute(sql);
            log.info("Patched legacy schema: added {}.{}", tableName, columnName);
        }
    }

    private void dropConstraintIfExists(String tableName, String constraintName, String sql) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.table_constraints where upper(table_name) = ? and upper(constraint_name) = ?",
            Integer.class,
            tableName,
            constraintName
        );
        if (count != null && count > 0) {
            jdbcTemplate.execute(sql);
            log.info("Patched legacy schema: dropped constraint {} on {}", constraintName, tableName);
        }
    }

    private void backfillProjectClosurePublicationState() {
        if (!tableExists("PROJECT_CLOSURE") || !columnExists("PROJECT_CLOSURE", "POSTER_PUBLICATION_STATE")) {
            return;
        }

        boolean hasPublishDecision = columnExists("PROJECT_CLOSURE", "POSTER_PUBLISH_DECISION");
        boolean hasPublished = columnExists("PROJECT_CLOSURE", "POSTER_PUBLISHED");
        if (!hasPublishDecision && !hasPublished) {
            return;
        }

        String publishedCondition = hasPublished
            ? "coalesce(poster_published, false) = true"
            : "poster_publish_decision = true";
        String privateCondition = hasPublishDecision
            ? (hasPublished
                ? "poster_publish_decision = false and coalesce(poster_published, false) = false"
                : "poster_publish_decision = false")
            : "false";
        applySilently("""
            update project_closure
            set poster_publication_state =
                case
                    when %s then 'PUBLISHED'
                    when %s then 'PRIVATE'
                    else 'UNDECIDED'
                end
            where poster_publication_state is null
            """.formatted(publishedCondition, privateCondition), "Backfilled PROJECT_CLOSURE.POSTER_PUBLICATION_STATE from legacy poster publication booleans");
    }

    private void backfillProjectShowcaseProfile() {
        if (!tableExists("PROJECT_SHOWCASE_PROFILE")) {
            return;
        }
        boolean hasPosterUrl = columnExists("PROJECT", "POSTER_URL");
        boolean hasAcademicYear = columnExists("PROJECT", "ACADEMIC_YEAR");
        boolean hasLikesCount = columnExists("PROJECT", "LIKES_COUNT");
        boolean hasIsExcellent = columnExists("PROJECT", "IS_EXCELLENT");
        if (!hasPosterUrl && !hasAcademicYear && !hasLikesCount && !hasIsExcellent) {
            return;
        }

        String posterExpression = hasPosterUrl ? "p.poster_url" : "null";
        String academicYearExpression = hasAcademicYear ? "p.academic_year" : "null";
        String likesExpression = hasLikesCount ? "coalesce(p.likes_count, 0)" : "0";
        String excellentExpression = hasIsExcellent
            ? "coalesce(p.is_excellent, false)"
            : "false";
        String posterCondition = hasPosterUrl ? "p.poster_url is not null" : "false";
        String academicYearCondition = hasAcademicYear ? "p.academic_year is not null" : "false";
        String likesCondition = hasLikesCount ? "p.likes_count is not null" : "false";
        String excellentCondition = hasIsExcellent ? "coalesce(p.is_excellent, false) = true" : "false";
        applySilently("""
            insert into project_showcase_profile (project_code, poster_url, academic_year, likes_count, is_excellent, updated_at)
            select p.project_code, %s, %s, %s, %s, current_timestamp
            from project p
            where (%s or %s or %s or %s)
              and not exists (
                  select 1 from project_showcase_profile s where s.project_code = p.project_code
              )
            """.formatted(
                posterExpression,
                academicYearExpression,
                likesExpression,
                excellentExpression,
                posterCondition,
                academicYearCondition,
                likesCondition,
                excellentCondition
            ), "Backfilled PROJECT_SHOWCASE_PROFILE from legacy PROJECT showcase columns");
    }

    private void backfillApplicationRound() {
        if (!tableExists("APPLICATION")
            || !columnExists("APPLICATION", "APPLICATION_ROUND")
            || !columnExists("APPLICATION", "SECOND_ROUND_APPLICATION")) {
            return;
        }

        applySilently("""
            update application
            set application_round =
                case
                    when coalesce(second_round_application, false) = true then 'SECOND_ROUND'
                    else 'NORMAL'
                end
            where application_round is null
            """, "Backfilled APPLICATION.APPLICATION_ROUND from legacy second-round boolean");
    }

    private void ensureApplicationSubmissionTable() {
        if (!tableExists("APPLICATION")) {
            return;
        }
        applySilently("""
            create table if not exists application_submission (
                application_id bigint not null primary key,
                cover_letter varchar(1000),
                selected_resume_url varchar(500),
                selected_resume_label varchar(100),
                group_leader_request boolean default false not null,
                requested_role varchar(20) default 'MEMBER' not null,
                created_at timestamp default current_timestamp not null,
                updated_at timestamp default current_timestamp not null,
                constraint fk_application_submission_application foreign key (application_id) references application(application_id)
            )
            """, "Ensured APPLICATION_SUBMISSION table exists");
    }

    private void backfillApplicationSubmission() {
        if (!tableExists("APPLICATION") || !tableExists("APPLICATION_SUBMISSION")) {
            return;
        }

        boolean hasCoverLetter = columnExists("APPLICATION", "COVER_LETTER");
        boolean hasSelectedResumeUrl = columnExists("APPLICATION", "SELECTED_RESUME_URL");
        boolean hasSelectedResumeLabel = columnExists("APPLICATION", "SELECTED_RESUME_LABEL");
        boolean hasGroupLeaderRequest = columnExists("APPLICATION", "IS_GROUP_LEADER_REQUEST");
        boolean hasAssignedRole = columnExists("APPLICATION", "ASSIGNED_ROLE");
        boolean hasCreatedAt = columnExists("APPLICATION", "CREATED_AT");
        boolean hasUpdatedAt = columnExists("APPLICATION", "UPDATED_AT");

        String coverLetterExpression = hasCoverLetter ? "a.cover_letter" : "null";
        String selectedResumeUrlExpression = hasSelectedResumeUrl ? "a.selected_resume_url" : "null";
        String selectedResumeLabelExpression = hasSelectedResumeLabel ? "a.selected_resume_label" : "null";
        String groupLeaderExpression = hasGroupLeaderRequest
            ? "coalesce(a.is_group_leader_request, false)"
            : hasAssignedRole
                ? "a.assigned_role = 'GROUP_LEADER'"
                : "false";
        String requestedRoleExpression = hasAssignedRole
            ? "coalesce(a.assigned_role, case when %s then 'GROUP_LEADER' else 'MEMBER' end)".formatted(groupLeaderExpression)
            : "case when %s then 'GROUP_LEADER' else 'MEMBER' end".formatted(groupLeaderExpression);
        String createdAtExpression = hasCreatedAt ? "coalesce(a.created_at, current_timestamp)" : "current_timestamp";
        String updatedAtExpression = hasUpdatedAt ? "coalesce(a.updated_at, current_timestamp)" : "current_timestamp";

        applySilently("""
            insert into application_submission (
                application_id,
                cover_letter,
                selected_resume_url,
                selected_resume_label,
                group_leader_request,
                requested_role,
                created_at,
                updated_at
            )
            select
                a.application_id,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s
            from application a
            where not exists (
                select 1 from application_submission s where s.application_id = a.application_id
            )
            """.formatted(
                coverLetterExpression,
                selectedResumeUrlExpression,
                selectedResumeLabelExpression,
                groupLeaderExpression,
                requestedRoleExpression,
                createdAtExpression,
                updatedAtExpression
            ), "Backfilled APPLICATION_SUBMISSION from legacy APPLICATION submission columns");
    }

    private void ensureApplicationInterviewTable() {
        if (!tableExists("APPLICATION")) {
            return;
        }
        applySilently("""
            create table if not exists application_interview (
                application_id bigint not null primary key,
                interview_slots varchar(1000),
                selected_interview_slot varchar(50),
                interview_accepted boolean,
                interview_mode varchar(20),
                interview_location_or_link varchar(500),
                invited_at timestamp,
                responded_at timestamp,
                updated_at timestamp default current_timestamp not null,
                constraint fk_application_interview_application foreign key (application_id) references application(application_id)
            )
            """, "Ensured APPLICATION_INTERVIEW table exists");
    }

    private void backfillApplicationInterview() {
        if (!tableExists("APPLICATION") || !tableExists("APPLICATION_INTERVIEW")) {
            return;
        }

        boolean hasInterviewSlots = columnExists("APPLICATION", "INTERVIEW_SLOTS");
        boolean hasSelectedInterviewSlot = columnExists("APPLICATION", "SELECTED_INTERVIEW_SLOT");
        boolean hasInterviewAccepted = columnExists("APPLICATION", "INTERVIEW_ACCEPTED");
        boolean hasInterviewMode = columnExists("APPLICATION", "INTERVIEW_MODE");
        boolean hasInterviewLocationOrLink = columnExists("APPLICATION", "INTERVIEW_LOCATION_OR_LINK");
        if (!hasInterviewSlots
            && !hasSelectedInterviewSlot
            && !hasInterviewAccepted
            && !hasInterviewMode
            && !hasInterviewLocationOrLink) {
            return;
        }

        boolean hasCreatedAt = columnExists("APPLICATION", "CREATED_AT");
        boolean hasUpdatedAt = columnExists("APPLICATION", "UPDATED_AT");
        boolean hasApplyTime = columnExists("APPLICATION", "APPLY_TIME");
        String interviewSlotsExpression = hasInterviewSlots ? "a.interview_slots" : "null";
        String selectedInterviewSlotExpression = hasSelectedInterviewSlot ? "a.selected_interview_slot" : "null";
        String interviewAcceptedExpression = hasInterviewAccepted ? "a.interview_accepted" : "null";
        String interviewModeExpression = hasInterviewMode ? "a.interview_mode" : "null";
        String interviewLocationOrLinkExpression = hasInterviewLocationOrLink ? "a.interview_location_or_link" : "null";
        String timestampExpression = firstExistingTimestampExpression(hasUpdatedAt, hasCreatedAt, hasApplyTime);
        String invitedAtExpression = "(case when %s is not null or %s is not null or %s is not null then %s else null end)"
            .formatted(interviewSlotsExpression, interviewModeExpression, interviewLocationOrLinkExpression, timestampExpression);
        String respondedAtExpression = "(case when %s is not null then %s else null end)"
            .formatted(interviewAcceptedExpression, timestampExpression);
        String rowCondition = java.util.stream.Stream.of(
                hasInterviewSlots ? "a.interview_slots is not null" : null,
                hasSelectedInterviewSlot ? "a.selected_interview_slot is not null" : null,
                hasInterviewAccepted ? "a.interview_accepted is not null" : null,
                hasInterviewMode ? "a.interview_mode is not null" : null,
                hasInterviewLocationOrLink ? "a.interview_location_or_link is not null" : null
            )
            .filter(value -> value != null)
            .collect(java.util.stream.Collectors.joining(" or "));

        applySilently("""
            insert into application_interview (
                application_id,
                interview_slots,
                selected_interview_slot,
                interview_accepted,
                interview_mode,
                interview_location_or_link,
                invited_at,
                responded_at,
                updated_at
            )
            select
                a.application_id,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s,
                %s
            from application a
            where (%s)
              and not exists (
                  select 1 from application_interview i where i.application_id = a.application_id
              )
            """.formatted(
                interviewSlotsExpression,
                selectedInterviewSlotExpression,
                interviewAcceptedExpression,
                interviewModeExpression,
                interviewLocationOrLinkExpression,
                invitedAtExpression,
                respondedAtExpression,
                timestampExpression,
                rowCondition
            ), "Backfilled APPLICATION_INTERVIEW from legacy APPLICATION interview columns");
    }

    private void ensureApplicationOfferTable() {
        if (!tableExists("APPLICATION")) {
            return;
        }
        applySilently("""
            create table if not exists application_offer (
                application_id bigint not null primary key,
                offer_expire_at timestamp,
                offered_at timestamp,
                responded_at timestamp,
                updated_at timestamp default current_timestamp not null,
                constraint fk_application_offer_application foreign key (application_id) references application(application_id)
            )
            """, "Ensured APPLICATION_OFFER table exists");
    }

    private void backfillApplicationOffer() {
        if (!tableExists("APPLICATION") || !tableExists("APPLICATION_OFFER") || !columnExists("APPLICATION", "OFFER_EXPIRE_AT")) {
            return;
        }

        boolean hasCreatedAt = columnExists("APPLICATION", "CREATED_AT");
        boolean hasUpdatedAt = columnExists("APPLICATION", "UPDATED_AT");
        boolean hasApplyTime = columnExists("APPLICATION", "APPLY_TIME");
        String timestampExpression = firstExistingTimestampExpression(hasUpdatedAt, hasCreatedAt, hasApplyTime);
        applySilently("""
            insert into application_offer (
                application_id,
                offer_expire_at,
                offered_at,
                responded_at,
                updated_at
            )
            select
                a.application_id,
                a.offer_expire_at,
                %s,
                case when a.status in ('ACCEPTED', 'REJECTED') then %s else null end,
                %s
            from application a
            where a.offer_expire_at is not null
              and not exists (
                  select 1 from application_offer o where o.application_id = a.application_id
              )
            """.formatted(timestampExpression, timestampExpression, timestampExpression), "Backfilled APPLICATION_OFFER from legacy APPLICATION offer timing");
    }

    private void ensureApplicationWithdrawalTable() {
        if (!tableExists("APPLICATION")) {
            return;
        }
        applySilently("""
            create table if not exists application_withdrawal (
                application_id bigint not null primary key,
                withdrawn_at timestamp not null,
                withdrawn_reason varchar(50) default 'STUDENT_WITHDRAWN' not null,
                created_at timestamp default current_timestamp not null,
                updated_at timestamp default current_timestamp not null,
                constraint fk_application_withdrawal_application foreign key (application_id) references application(application_id)
            )
            """, "Ensured APPLICATION_WITHDRAWAL table exists");
    }

    private void backfillApplicationWithdrawal() {
        if (!tableExists("APPLICATION") || !tableExists("APPLICATION_WITHDRAWAL")) {
            return;
        }

        boolean hasWithdrawnAt = columnExists("APPLICATION", "WITHDRAWN_AT");
        boolean hasNote = columnExists("APPLICATION", "NOTE");
        if (!hasWithdrawnAt && !hasNote) {
            return;
        }

        boolean hasCreatedAt = columnExists("APPLICATION", "CREATED_AT");
        boolean hasUpdatedAt = columnExists("APPLICATION", "UPDATED_AT");
        boolean hasApplyTime = columnExists("APPLICATION", "APPLY_TIME");
        String timestampExpression = firstExistingTimestampExpression(hasUpdatedAt, hasCreatedAt, hasApplyTime);
        String withdrawnAtExpression = hasWithdrawnAt
            ? "coalesce(a.withdrawn_at, %s)".formatted(timestampExpression)
            : timestampExpression;
        String noteExpression = hasNote
            ? """
                case
                    when a.note in ('STUDENT_WITHDRAWN', 'WITHDRAWN_BY_SECOND_ROUND_OPEN', 'WITHDRAWN_AFTER_APPROVED_EXIT')
                    then a.note
                    else 'STUDENT_WITHDRAWN'
                end
                """
            : "'STUDENT_WITHDRAWN'";
        String rowCondition = java.util.stream.Stream.of(
                hasWithdrawnAt ? "a.withdrawn_at is not null" : null,
                hasNote ? "a.note is not null" : null,
                "a.status = 'WITHDRAWN'"
            )
            .filter(value -> value != null)
            .collect(java.util.stream.Collectors.joining(" or "));

        applySilently("""
            insert into application_withdrawal (
                application_id,
                withdrawn_at,
                withdrawn_reason,
                created_at,
                updated_at
            )
            select
                a.application_id,
                %s,
                %s,
                %s,
                %s
            from application a
            where (%s)
              and not exists (
                  select 1 from application_withdrawal w where w.application_id = a.application_id
              )
            """.formatted(
                withdrawnAtExpression,
                noteExpression,
                timestampExpression,
                timestampExpression,
                rowCondition
            ), "Backfilled APPLICATION_WITHDRAWAL from legacy APPLICATION withdrawal fields");
    }

    private String firstExistingTimestampExpression(boolean hasUpdatedAt, boolean hasCreatedAt, boolean hasApplyTime) {
        if (hasUpdatedAt && hasCreatedAt && hasApplyTime) {
            return "coalesce(a.updated_at, a.created_at, a.apply_time, current_timestamp)";
        }
        if (hasUpdatedAt && hasCreatedAt) {
            return "coalesce(a.updated_at, a.created_at, current_timestamp)";
        }
        if (hasUpdatedAt && hasApplyTime) {
            return "coalesce(a.updated_at, a.apply_time, current_timestamp)";
        }
        if (hasCreatedAt && hasApplyTime) {
            return "coalesce(a.created_at, a.apply_time, current_timestamp)";
        }
        if (hasUpdatedAt) {
            return "coalesce(a.updated_at, current_timestamp)";
        }
        if (hasCreatedAt) {
            return "coalesce(a.created_at, current_timestamp)";
        }
        if (hasApplyTime) {
            return "coalesce(a.apply_time, current_timestamp)";
        }
        return "current_timestamp";
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.tables where upper(table_name) = ?",
            Integer.class,
            tableName
        );
        return count != null && count > 0;
    }

    private boolean columnExists(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.columns where upper(table_name) = ? and upper(column_name) = ?",
            Integer.class,
            tableName,
            columnName
        );
        return count != null && count > 0;
    }

    private void dropColumnIfExists(String tableName, String columnName, String sql) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.columns where upper(table_name) = ? and upper(column_name) = ?",
            Integer.class,
            tableName,
            columnName
        );
        if (count != null && count > 0) {
            applySilently(sql, "Patched legacy schema: dropped " + tableName + "." + columnName);
        }
    }

    private void dropTableIfExists(String tableName, String sql) {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from information_schema.tables where upper(table_name) = ?",
            Integer.class,
            tableName
        );
        if (count != null && count > 0) {
            applySilently(sql, "Patched legacy schema: dropped table " + tableName);
        }
    }

    private void applySilently(String sql, String successMessage) {
        try {
            jdbcTemplate.execute(sql);
            log.info(successMessage);
        } catch (Exception exception) {
            log.debug("Ignored legacy schema patch failure for SQL: {}", sql, exception);
        }
    }
}
