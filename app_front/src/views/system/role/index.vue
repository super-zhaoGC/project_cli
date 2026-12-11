<template>
  <div class="app-container">
    <!-- 顶部查询：按角色名称筛选，inline 使表单项横向排列 -->
    <el-form :model="query" ref="queryRef" label-width="70px" inline>
      <el-form-item label="角色名称" prop="roleName">
        <el-input v-model="query.roleName" placeholder="请输入角色名称" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 顶部按钮：修改/删除的禁用状态由表格选中行数（single、multple）控制 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleInsert">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button :disabled="single" type="success" plain icon="Edit" @click="handleUpdate">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button :disabled="multple" type="danger" plain icon="Delete" @click="handleDelete">删除</el-button>
      </el-col>
    </el-row>

    <!-- 列表：勾选变化时触发 handleSelectionChange，同步已选 id 与按钮禁用状态 -->
    <el-table :data="roleList" style="width: 100%" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column prop="roleId" label="角色编号" width="180" align="center" />
      <el-table-column prop="roleName" label="角色名称" align="center" />
      <el-table-column prop="roleSort" label="角色顺序" align="center" />
      <!-- 行内操作：直接传入当前行数据，无需先勾选表格 -->
      <el-table-column label="操作" align="center" width="200">
        <template #default="scope">
          <el-button type="primary" plain icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button type="danger" plain icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件：总数与页码、每页条数双向绑定，翻页后重新请求列表 -->
    <pagination :total="total" v-model:page="query.pageNum" v-model:limit="query.pageSize" @pagination="getList" />

    <!-- 添加或修改角色对话框：新增与修改复用同一个弹窗，由 open 与 title 区分 -->
    <vxe-modal :title="title" v-model="open" width="500px" showFooter show-maximize resize>
      <!-- 弹窗内表单：校验规则由 rules 提供，提交时调用 submitForm -->
      <el-form ref="roleRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色顺序" prop="roleSort">
          <el-input v-model="form.roleSort" placeholder="请输入角色顺序" />
        </el-form-item>
        <!-- 菜单权限树：带复选框，保存时收集勾选与半选的菜单 id -->
        <el-form-item label="菜单权限">
          <el-tree style="width: 100%;" :data="menuOptions" show-checkbox default-expand-all ref="menuRef" node-key="id"
            :props="{ label: 'label', children: 'children' }" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div>
          <el-button type="primary" @click="submitForm">保存</el-button>
          <el-button @click="open = false">取消</el-button>
        </div>
      </template>
    </vxe-modal>

  </div>
</template>

<script setup>
// 引入 Vue 组合式 API：onMounted 生命周期、ref 响应式数据、nextTick 等待 DOM 更新
import { onMounted, ref, nextTick } from "vue";
// 引入本模块的角色接口（getRoleList 为预留的全量列表接口，当前页面未使用）
import { insertRole, selectRoleList, selectRoleById, deleteRoleById, getRoleList, updateRole } from "./api.js";
// 引入 Element Plus 的消息提示与二次确认弹窗
import { ElMessage, ElMessageBox } from "element-plus";
// 引入菜单模块接口：getMenuTree 获取完整菜单树，selectRoleMenuTree 查询角色已授权的菜单树
import { selectRoleMenuTree, getMenuTree } from "../menu/api.js"

//表单实例
const roleRef = ref()

//对话框title
const title = ref('')

//对话框是否打开
const open = ref(false)

//表单参数
// 表单初始数据：每次新增都返回一个新对象，避免多次打开共用同一份引用
const createEmptyForm = () => ({
  roleId: null,
  roleName: null,
  roleSort: null,
  menuIds: []
})

// 弹窗表单数据：新增时为空表单，修改时由接口详情数据覆盖
const form = ref(createEmptyForm())

//表单校验
const rules = ref({
  roleName: [
    { required: true, message: '请输入角色名称', trigger: 'blur' }
  ],
  roleSort: [
    { required: true, message: '请输入角色顺序', trigger: 'blur' }
  ],
})

//新增按钮
const handleInsert = () => {
  // 重置表单与菜单树数据，防止残留上一次的编辑内容
  form.value = createEmptyForm()
  menuOptions.value = []
  // 新增场景下加载完整菜单树，供用户勾选授权范围
  getMenuTree().then((res) => {
    menuOptions.value = res.data
  })
  open.value = true
  title.value = '新增角色'
}

//修改按钮
// row 为行内操作传入的当前行；顶部按钮调用时 row 为空，需回退到表格已勾选的第一条
const handleUpdate = (row) => {
  const roleId = row?.roleId ?? ids.value?.[0]

  // 未选择任何角色时给出提示并终止操作
  if (roleId == null) {
    ElMessage.warning('请选择要修改的角色')
    return
  }

  // 先发起菜单树请求，与详情请求并行获取角色已授权的菜单
  const roleMenu = getSelectRoleMenuTree(roleId)

  // 查询角色详情并回填表单
  selectRoleById(roleId).then(res => {
    form.value = res.data
    open.value = true
    title.value = '修改角色'
    //等待DOM更新完成后, 把该角色已经勾选的菜单设置到树上
    nextTick(() => {
      roleMenu.then((res) => {
        //获取该角色已经选中的菜单key数组
        let checkedIds = res.checkedIds
        //遍历所有已经选中的菜单key, 在菜单树组件中设置选中状态
        // deep 为 false，表示只勾选当前节点，不联动自动勾选父子节点
        checkedIds.forEach((v) => {
          nextTick(() => {
            menuRef.value.setChecked(v, true, false)
          })
        })
      })
    })
  })
}

//删除按钮
// row 为行内操作传入的当前行；顶部按钮调用时 row 为空，删除表格中已勾选的全部角色
const handleDelete = (row) => {
  const roleId = row?.roleId ?? ids.value

  // 未选择任何角色时给出提示并终止操作
  if (roleId == null) {
    ElMessage.warning('请选择要删除的角色')
    return
  }
  console.log('roleId', roleId);

  // 二次确认，防止误删
  ElMessageBox.confirm(
    '确认删除选中角色吗？',
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    // 确认后调用删除接口并刷新列表
    deleteRoleById(roleId).then(res => {
      ElMessage.success('删除成功')
      getList()
    })
  })

}

// 获取菜单树中所有被选中的节点 id
// 包含完整勾选的节点与半选（父节点）节点，保证提交的菜单权限路径完整
const getMenuAllCheckedIds = () => {
  let checkedIds = menuRef.value.getCheckedKeys()
  let halfCheckedIds = menuRef.value.getHalfCheckedKeys()
  checkedIds.unshift.apply(checkedIds, halfCheckedIds) // 合并两个数组
  return checkedIds
}

//保存按钮
const submitForm = () => {
  // 校验表单，全部通过后才收集菜单权限并提交
  roleRef.value.validate(valid => {
    if (valid) {
      // 收集菜单树勾选的节点，作为角色的菜单权限
      form.value.menuIds = getMenuAllCheckedIds()
      // 存在 roleId 说明是修改操作，否则为新增操作
      if (form.value.roleId != null) {
        //修改(后面章节)
        updateRole(form.value).then(res => {
          ElMessage.success('修改成功')
          open.value = false
          getList()
        })
      } else {
        insertRole(form.value).then(res => {
          ElMessage.success('新增成功')
          open.value = false
          getList()
        })
      }
    }
  })
}

//顶部查询表单实例
const queryRef = ref()

//查询参数：页码、每页条数与查询条件
const query = ref({
  pageNum: 1,
  pageSize: 10,
  roleName: null,
})

//角色列表数据
const roleList = ref([])

//数据总数
const total = ref(0)

//当前是否未选中单行：为 true 时禁用“修改”按钮
const single = ref(true)

//当前是否未选中多行：为 true 时禁用“删除”按钮
const multple = ref(true)

//已勾选的id数组
const ids = ref([])

//多选时的触发方法
const handleSelectionChange = (selection) => {
  // 记录当前勾选的角色 id，供顶部修改、删除按钮使用
  ids.value = selection.map(item => item.roleId)
  console.log('ids', ids.value);
  // 恰好选中一条时允许修改，未选中时允许删除
  single.value = selection.length != 1
  multple.value = !selection.length
}

//查询数据：按分页参数请求角色列表并回填表格与总数
const getList = () => {
  selectRoleList(query.value).then(res => {
    roleList.value = res.rows
    total.value = res.total
  })
}

//搜索按钮
const handleQuery = () => {
  // 重新查询时回到第一页，避免停留在超出范围的页码导致空列表
  query.value.pageNum = 1
  getList()
}

//重置按钮
const resetQuery = () => {
  // 清空查询表单后按第一页重新查询
  queryRef.value.resetFields()
  handleQuery()
}

//菜单权限树：新增时为全部菜单，修改时为该角色有权限的菜单
const menuOptions = ref([])

//菜单树组件实例：用于读取勾选状态与回显已选菜单
const menuRef = ref()

// 获取指定角色已授权的菜单树，返回结果包含菜单列表与已勾选的菜单 id
const getSelectRoleMenuTree = (roleId) => {
  return selectRoleMenuTree(roleId).then(res => {
    // 先清空再赋值，确保树组件数据源被重置
    menuOptions.value = []
    menuOptions.value = res.menus
    return res
  })
}

// 页面加载时初始化列表数据
onMounted(() => {
  getList()
})
</script>

<style scoped></style>