<template>
  <!-- 分页容器：hidden 为 true 时整块隐藏（比如只有一页时） -->
  <div v-show="!hidden" class="pagination-container">
    <el-pagination
      :current-page="page"
      :page-size="limit"
      :page-sizes="pageSizes"
      :layout="layout"
      :total="total"
      :background="background"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />
  </div>
</template>

<script setup>
/**
 * 通用分页组件（el-pagination 的二次封装）
 *
 * 用法：
 *   <pagination :total="total" v-model:page="query.pageNum" v-model:limit="query.pageSize" @pagination="getList" />
 *
 * 说明：
 * - page / limit 用 v-model 双向绑定，组件内部通过 update:page / update:limit 回写父组件
 * - 页码或每页条数变化后触发一次 pagination 事件，父组件在那里重新请求列表
 */
const props = defineProps({
  // 数据总条数
  total: {
    type: Number,
    required: true
  },
  // 当前页码（对应 v-model:page）
  page: {
    type: Number,
    default: 1
  },
  // 每页条数（对应 v-model:limit）
  limit: {
    type: Number,
    default: 10
  },
  // 每页条数候选值
  pageSizes: {
    type: Array,
    default: () => [10, 20, 30, 50]
  },
  // 分页栏布局：总数 / 每页条数 / 上一页 / 页码 / 下一页 / 跳转
  layout: {
    type: String,
    default: 'total, sizes, prev, pager, next, jumper'
  },
  // 是否显示背景色
  background: {
    type: Boolean,
    default: true
  },
  // 是否隐藏整个分页组件
  hidden: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:page', 'update:limit', 'pagination'])

// 切换每页条数：页码重置到第一页，否则可能停留在不存在的页码上
const handleSizeChange = (val) => {
  emit('update:limit', val)
  emit('update:page', 1)
  emit('pagination')
}

// 切换页码
const handleCurrentChange = (val) => {
  emit('update:page', val)
  emit('pagination')
}
</script>

<style scoped>
.pagination-container {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
