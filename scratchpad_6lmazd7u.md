# Task: Verify Application Center

## Checklist
- [ ] Navigate to http://localhost:5174/teacher/applications
- [ ] Login if required (prof.sun / Password123!)
- [ ] Verify masked student names in the list
- [ ] Take screenshot of the Application List
- [ ] Click '查看档案' (View Profile)
- [ ] Check '预览简历' (Resume Preview) content (PDF or fallback)
- [ ] Take screenshot of the Student Profile modal
- [ ] Report findings

## Progress
- Initialized scratchpad.
- Encountered Vite build error: `Failed to resolve import "@/mock/teacherDemoData" from "src/views/teacher/TeacherApplicationsView.vue"`.
- Error is at line 19 of `src/views/teacher/TeacherApplicationsView.vue`.
- Dashboard is accessible, but Application view is blank because of this build error.
- Reported blocker: Main agent needs to fix the missing import in `TeacherApplicationsView.vue`.
