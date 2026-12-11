<template>
  <!-- 根节点：若菜单项未设置 hidden（不隐藏），则渲染该项 -->
  <div v-if="!item.hidden">
    <!-- 场景一：只有一个可见子菜单项（或没有子菜单），直接渲染为单个菜单项 -->
    <template v-if="shouldShowSingleItem">
      <!-- 通过 app-link 包裹菜单项，实现点击跳转到该子项对应的路由 -->
      <app-link :to="singleItemPath">
        <el-menu-item :index="singleItemPath">
          <!-- 菜单图标：优先取子项的图标，子项没有则取父项图标 -->
          <svg-icon :icon-class="onlyOneChild.meta.icon || (item.meta && item.meta.icon) || ''" style="margin-left: 10px;" />
          <!-- 插槽 title：用于显示菜单项的文字标题 -->
          <template #title>
            <span style="margin-left: 2px;">{{ onlyOneChild.meta.title }}</span>
          </template>
        </el-menu-item>
      </app-link>
    </template>

    <!-- 场景二：有多个可见子菜单项，渲染为可展开的子菜单 -->
    <el-sub-menu v-else :index="resolvePath(item.path)" teleported>
      <!-- 子菜单标题区域：显示父级菜单的图标和名称 -->
      <template v-if="item.meta" #title>
        <svg-icon :icon-class="item.meta.icon || ''" style="margin-left: 10px;" />
        <span style="margin-left: 2px;">{{ item.meta.title }}</span>
      </template>

      <!-- 递归渲染子菜单项，以父级菜单的完整路径作为子项的基础路径，支持无限层级的菜单嵌套 -->
      <sidebar-item v-for="child in item.children" :key="child.path" :item="child" :base-path="resolvePath(child.path)"
        is-next />

    </el-sub-menu>
  </div>
</template>

<script setup>
import { computed } from "vue"
import AppLink from "./AppLink.vue"
import SvgIcon from "@/components/SvgIcon/index.vue"

// 组件 props 定义
const props = defineProps({
  // 当前菜单项数据（包含 path、meta、children 等路由配置信息）
  item: {
    type: Object,
    required: true
  },
  // 是否为嵌套子级菜单项（用于区分根级菜单，递归渲染时传入）
  isNext: {
    type: Boolean,
    default: false
  },
  // 父级菜单的完整路径，用于拼接当前菜单项的完整路径
  basePath: {
    type: String,
    default: ''
  }
})


// 计算当前菜单项中"唯一可见子项"的显示逻辑：
// - 若只有一个可见子项，则返回该子项（此时父级菜单可折叠为单项展示，避免出现多余的二级菜单）
// - 若没有可见子项，则返回当前项自身并标记 noShowingChildren，用于处理无子菜单的情况
// - 若有多个可见子项，则返回 null（需要展示为可展开的多级子菜单）
const onlyOneChild = computed(() => {
  const children = props.item.children || []
  const showingChildren = children.filter(child => !child.hidden)

  if (showingChildren.length === 1) {
    return showingChildren[0]
  }
  if (showingChildren.length === 0) {
    return {
      ...props.item,
      path: '',
      noShowingChildren: true
    }
  }
  return null

})

// 是否渲染为单个菜单项：
// 条件：存在唯一子项，且该子项没有下级子菜单（或父级没有子项可展示），同时父级未被强制展开（alwaysShow）
const shouldShowSingleItem = computed(() => {
  return onlyOneChild.value && (!onlyOneChild.value.children || onlyOneChild.value.noShowingChildren) && !props.item.alwaysShow
})

// 单个菜单项的完整跳转路径：
// - 父级只有一个子项时，使用该子项的 path（resolvePath 会基于 basePath 拼接成完整路径）
// - 父级没有子项时，onlyOneChild 退化为父项自身且 path 为空串，resolvePath 拼接后即为父项完整路径
const singleItemPath = computed(() => {
  return resolvePath(onlyOneChild.value.path)
})

// 拼接完整的路由路径：将父级基础路径与当前路径合并，
// 并清理多余斜杠（如 "//"、"//" 合并为 "/"，并去除末尾的 "/"），避免路径重复
const resolvePath = (routePath) => {
  const fullPath = props.basePath + "/" + routePath

  if (!fullPath) return fullPath
  return fullPath.replace("//", "/").replace(/\/$/, "")
}

</script>

<style scoped></style>