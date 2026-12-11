<template>
  <!-- 侧边栏整体使用滚动条容器，菜单内容过多时可滚动显示 -->
  <el-scrollbar>
    <!-- 菜单容器：default-active 指定当前高亮激活的菜单项，由路由计算得出 -->
    <el-menu :default-active="activeMenu" class="sidebar-menu">
      <!-- 遍历侧边栏路由配置，逐条渲染菜单项；
           SidebarItem 支持递归，会根据 item.children 自动展开为多级子菜单，
           这里传入 base-path 作为根级菜单路径 -->
      <sidebar-item :item="menuItem" v-for="(menuItem, index) in sidebarRoutes" :key="menuItem.path + index"
        :base-path="menuItem.path">
      </sidebar-item>
    </el-menu>
  </el-scrollbar>
</template>

<script setup>
import { computed, ref } from "vue"
import SidebarItem from "./SidebarItem.vue";
import { useRoute } from "vue-router";
import useRouteStore from "@/stores/modules/routerStore.js";

// 获取当前路由实例，用于计算激活菜单项
const route = useRoute()
const routeStore = useRouteStore()
// 侧边栏菜单的路由配置数据：
// - 每项对应一个一级菜单，通过 meta.title 显示名称、meta.icon 显示图标、meta.hidden 控制是否隐藏
// - children 表示多级子菜单，会被 SidebarItem 递归渲染
// 注意：此处为写死的静态菜单配置，后续可改为从路由表或后端接口动态生成的菜单

const sidebarRoutes = computed(() => routeStore.sideBarRoutes)
// const sidebarRoutes = ref([
//   {
//     path: "/index",
//     meta: {
//       title: "首页",
//       icon: "首页",
//       hidden: false
//     },
//   },
//   {
//     path: '/system',
//     meta: { title: '系统管理', icon: '系统管理', hidden: false },
//     children: [
//       {
//         path: '/user',
//         meta: { title: '用户管理', icon: '用户管理', hidden: false }
//       },
//       {
//         path: '/role',
//         meta: { title: '角色管理', icon: '角色管理', hidden: false }
//       },
//       {
//         path: '/menu',
//         meta: { title: '菜单管理', icon: '菜单管理', hidden: false }
//       },
//     ]
//   }
// ])

// 当前激活的菜单项路径：
// 优先取路由 meta 中配置的 activeMenu（用于高亮与其关联的菜单项），
// 未配置时则使用当前路由自身的 path 作为高亮目标
const activeMenu = computed(() => {
  const { meta, path } = route
  return meta.activeMenu || path
})

</script>

<style scoped>
.sidebar-menu {
  padding: 8px 0;
  border-right: none;
}

/* 侧边栏菜单项默认样式：设置文字颜色和高度 */
.sidebar-menu :deep(.el-menu-item) {
  color: #606266;
  height: 55px;
}

/* 侧边栏菜单项激活（选中）时的样式：主题色高亮背景、白色文字、圆角卡片效果 */
.sidebar-menu :deep(.el-menu-item).is-active {
  background: var(--el-color-primary) !important;
  color: #fff;
  position: relative;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
  border-radius: 8px;
}
</style>