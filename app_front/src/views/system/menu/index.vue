<template>
  <div>
    <!-- 顶部查询 -->
    <el-form :model="query" ref="queryRef" label-width="70px" inline>
      <el-form-item label="菜单名称" prop="menuName">
        <el-input v-model="query.menuName" placeholder="请输入菜单名称"></el-input>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <!-- 顶部按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="plus" @click="handleInsert">新增</el-button>
      </el-col>
    </el-row>

    <!-- 列表 -->
    <el-table :data="menuList" style="width: 100%;" border row-key="menuId"
      :tree-props="{ children: 'children', hasChildren: 'hasChildren' }">
      <el-table-column prop="menuName" label="菜单名称" align="center"></el-table-column>
      <el-table-column prop="icon" label="图标" align="center" width="100">
        <template #default="scope">
          <svg-icon :icon-class="scope.row.icon"></svg-icon>
        </template>
      </el-table-column>
      <el-table-column prop="menuSort" label="排序" align="center" width="100"></el-table-column>
      <el-table-column prop="component" label="组件路径" align="center"></el-table-column>
      <el-table-column label="操作" align="center" width="200">
        <template #default="scope">
          <el-button type="primary" plain icon="edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button type="danger" plain icon="delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加或修改菜单对话框 -->
    <vxe-modal :title="title" v-model="open" width="40%" showFooter show-maximize resize>
      <el-form ref="menuRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="上级菜单">
              <el-tree-select v-model="form.parentId" :data="menuOptions"
                :props="{ value: 'menuId', label: 'menuName', children: 'children' }" check-strictly value-key="menuId"
                placeholder="选择上级菜单" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单类型" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio value="M">目录</el-radio>
                <el-radio value="C">菜单</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="菜单图标" prop="icon">
              <el-popover placement="bottom-start" :width="550" trigger="click">
                <template #reference>
                  <el-input v-model="form.icon" placeholder="点击选择图标" @blur="">
                    <template #prefix>
                      <!-- 已选图标: 显示图标本体; 未选: 显示搜索图标 -->
                      <svg-icon :icon-class="form.icon" v-if="form.icon" style="height: 32px;width: 16px;" />
                      <el-icon v-else>
                        <Search />
                      </el-icon>
                    </template>
                  </el-input>
                </template>
                <icon-select ref="iconSelectRef" @selected="selectedIcon" />
              </el-popover>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示排序" prop="menuSort">
              <el-input-number v-model="form.menuSort" :min="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="菜单名称" prop="menuName">
              <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.menuType === 'C'">
            <el-form-item label="路由地址" prop="path">
              <el-input v-model="form.path" placeholder="请输入路由地址" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12" v-if="form.menuType === 'C'">
            <el-form-item label="组件路径" prop="component">
              <el-input v-model="form.component" placeholder="请输入组件路径" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div>
          <el-button type="primary" @click="handleSubmit">保存</el-button>
          <el-button @click="open = false">取消</el-button>
        </div>
      </template>
    </vxe-modal>

  </div>
</template>

<script setup>
import SvgIcon from '@/components/SvgIcon/index.vue'
import { onMounted, ref } from 'vue'
import { selectMenuList, createMenu, selectMenuByMenuId, updateMenu, deleteMenu } from '@/views/system/menu/api'
import { ElMessage, ElMessageBox } from 'element-plus'

const menuList = ref([])

const queryRef = ref()

const query = ref({
  menuName: null
})

const getList = () => {
  selectMenuList(query.value).then(res => {
    if (query.value.menuName != null) {
      menuList.value = res.data
    } else {
      menuList.value = buildTree(res.data, 0)
    }
  })
}

// 把扁平菜单列表按 parentId 组装成树
// 关键: result.push(item) 必须写在 if 里面——只收集「当前这一层」的节点。
// 之前 push 写在 if 外面，每一层都会把全部节点塞进结果里，
// 于是父节点会出现在自己的 children 里（自引用），el-table 递归渲染时
// 就会抛 RangeError: Maximum call stack size exceeded。
const buildTree = (data, parentId = 0) => {
  const result = []
  for (const item of data) {
    if (item.parentId === parentId) {
      //递归查找当前菜单的所有子菜单
      const children = buildTree(data, item.menuId)
      //如果找到了子菜单
      if (children.length > 0) {
        //将子菜单的数组挂载到当前菜单的children数组属性下
        item.children = children
      }
      //将处理好的菜单项加入到结果数组中
      result.push(item)
    }
  }
  return result
}


const handleQuery = () => {
  getList()
}

const resetQuery = () => {
  queryRef.value.resetFields()
  handleQuery()
}

onMounted(() => {
  getList()
})
const open = ref(false)

const createForm = () => {
  return {
    menuId: null,
    parentId: null,
    menuName: null,
    icon: null,
    menuType: "M",
    menuSort: null,
    path: null,
    component: null
  }
}
const form = ref(createForm())
const title = ref('')
const handleInsert = () => {
  form.value = createForm()
  title.value = '新增菜单'
  open.value = true
  getTreeSelect()
}
const menuOptions = ref([])

const getTreeSelect = () => {
  selectMenuList().then(res => {
    const menu = {
      menuId: 0,
      menuName: '主目录',
      children: []
    }
    menu.children = buildTree(res.data, 0)
    menuOptions.value = [menu]
  })
}
//表单校验
const rules = ref({
  menuName: [
    { required: true, message: '请输入菜单名称', trigger: 'blur' }
  ],
  menuSort: [
    { required: true, message: '请输入菜单顺序', trigger: 'blur' }
  ],
  path: [
    { required: true, message: '请输入路由顺序', trigger: 'blur' }
  ],
  component: [
    { required: true, message: '请输入组件路径', trigger: 'blur' }
  ],
})

//图标选择器实例
const iconSelectRef = ref()
//选择图标回调事件
const selectedIcon = (name) => {
  form.value.icon = name
}

const menuRef = ref()

//修改菜单
const handleUpdate = (row) => {
  form.value = row
  title.value = '修改菜单'
  open.value = true
  getTreeSelect()
}


//提交表单
const handleSubmit = () => {
  menuRef.value.validate((valid) => {
    if (valid) {
      if (form.value.menuId != null) {
        updateMenu(form.value).then(res => {
          ElMessage.success('更新成功')
          open.value = false
          getList()
        })

      } else {
        createMenu(form.value).then(res => {
          ElMessage.success('新增成功')
          open.value = false
          getList()
        })
      }
    }
  })
}

const handleDelete = (row) => {
  const menuId = row?.menuId
  if (menuId == null) {
    ElMessage.warning('请选择要删除的菜单')
    return
  }
  ElMessageBox.confirm(
    '确认删除选中菜单吗？',
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    deleteMenu(menuId).then(res => {
      ElMessage.success('删除成功')
      getList()
    })
  })
}



</script>

<style scoped></style>
