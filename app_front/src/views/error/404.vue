<template>
  <div class="not-found">
    <h1>404</h1>
    <p>页面不存在：{{ $route.fullPath }}</p>
    <el-button type="primary" @click="$router.push('/index')">返回首页</el-button>
  </div>
</template>

<script setup>
// 通配路由用的 404 页面
// 作用有两个：
// 1. 真正输错地址时给用户一个提示，而不是白屏；
// 2. 让 constantRoutes 能匹配任意路径，刷新动态路由页面时不会再触发
//    [VUE_ROUTER_R0004] No match found 的开发期警告
</script>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100vh;
  gap: 12px;
  color: #606266;
}
</style>
