<!-- 菜单链接封装组件：将传入的插槽内容包裹在 router-link 中，实现侧边栏菜单项的页面跳转 -->
<template>
  <!-- 导航链接，跳转目标由外部传入的 to 属性决定 -->
  <router-link :to="to">
    <!-- 插槽：由父组件传入菜单项内容（如菜单名称图标等） -->
    <slot></slot>
  </router-link>
</template>

<script setup>
// 声明组件 props：to 为必填的导航目标路由地址
defineProps({
  to: {
    type: String,
    required: true
  }
})
</script>

<style scoped></style>