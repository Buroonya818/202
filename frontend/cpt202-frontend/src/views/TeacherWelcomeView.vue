<template>
  <section class="welcome-panel teacher-panel">
    <p class="tag">Teacher Overview</p>
    <h2>欢迎来到教师工作台</h2>
    <p>这里是教师端默认欢迎视图，可继续扩展项目管理、简历审核、团队配置等业务子页面。</p>
  </section>
</template>

<script setup>
</script>

<style scoped>
.welcome-panel {
  height: 100%;
  min-height: 320px;
  padding: 36px;
  border-radius: 30px;
}

.teacher-panel {
  background:
    radial-gradient(circle at top left, rgba(251, 191, 36, 0.2), transparent 22%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.82), rgba(255, 237, 213, 0.8));
  color: #1f2937;
}

.tag,
h2,
p {
  margin: 0;
}

.tag {
  color: #c2410c;
  font-size: 0.82rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

h2 {
  margin-top: 12px;
  font-size: 2rem;
}

p {
  max-width: 680px;
  margin-top: 14px;
  color: #57534e;
  line-height: 1.8;
}
</style>
