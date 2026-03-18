<template>
  <section class="welcome-panel student-panel">
    <p class="tag">Student Overview</p>
    <h2>欢迎来到学生工作台</h2>
    <p>这里是学生端默认占位视图。后续子页面将通过当前 Dashboard 内部的 <code>&lt;router-view /&gt;</code> 加载。</p>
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
  color: #0f172a;
}

.student-panel {
  background:
    radial-gradient(circle at top right, rgba(96, 165, 250, 0.18), transparent 22%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.72), rgba(224, 242, 254, 0.62));
}

.tag,
h2,
p {
  margin: 0;
}

.tag {
  color: #0ea5e9;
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
  color: #475569;
  line-height: 1.8;
}
</style>
