<template>
  <section class="welcome-panel admin-panel">
    <p class="tag">Admin Overview</p>
    <h2>欢迎来到管理员控制中枢</h2>
    <p>这里是管理员端默认占位视图。后续可继续挂载实时监控、推荐策略、盲审控制与内容仲裁等模块。</p>
  </section>
</template>

<script setup>
</script>

<style scoped>
.welcome-panel {
  position: relative;
  height: 100%;
  min-height: 320px;
  padding: 36px;
  overflow: hidden;
  border-radius: 28px;
}

.admin-panel {
  background:
    radial-gradient(circle at top right, rgba(34, 211, 238, 0.15), transparent 24%),
    linear-gradient(135deg, rgba(15, 23, 42, 0.9), rgba(17, 24, 39, 0.88));
  color: #e2e8f0;
}

.admin-panel::after {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(rgba(34, 211, 238, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(34, 211, 238, 0.04) 1px, transparent 1px);
  background-size: 28px 28px;
  pointer-events: none;
}

.tag,
h2,
p {
  position: relative;
  z-index: 1;
  margin: 0;
}

.tag {
  color: #67e8f9;
  font-size: 0.82rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

h2 {
  margin-top: 12px;
  font-size: 2rem;
}

p {
  max-width: 680px;
  margin-top: 14px;
  color: #94a3b8;
  line-height: 1.8;
}
</style>
