<template>
  <div class="app-container">
    <!-- 顶部查询 -->
    <el-form :model="query" ref="queryRef" label-width="70px" inline>
      <el-form-item label="用户名称" prop="userName">
        <el-input v-model="query.userName" placeholder="请输入用户名称" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 顶部按钮 -->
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

    <!-- 列表 -->
    <el-table :data="userList" style="width: 100%" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column prop="userId" label="用户编号" width="180" align="center" />
      <el-table-column prop="userName" label="用户名" align="center" />
      <el-table-column prop="roleName" label="角色" align="center" />
      <el-table-column prop="sex" label="性别" align="center">
        <template #default="scope">
          <span v-if="scope.row.sex === 0">男</span>
          <span v-else-if="scope.row.sex === 1">女</span>
          <span v-else>未设置</span>
        </template>
      </el-table-column>
      <el-table-column prop="avatar" label="头像" align="center">
        <template #default="scope">
          <el-avatar :size="50" :src="scope.row.avatar ? baseUrl + scope.row.avatar : defaultAvatar" />
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="200">
        <template #default="scope">
          <el-button type="primary" plain icon="Edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button type="danger" plain icon="Delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页组件 -->
    <pagination :total="total" v-model:page="query.pageNum" v-model:limit="query.pageSize" @pagination="getList" />

    <!--  新增或修改用户对话框  -->
    <vxe-modal :title="title" v-model="open" width="500px" showFooter show-maximize resize @show="handleModalShow">
      <el-form ref="userRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="userName">
          <el-input v-model="form.userName" />
        </el-form-item>
        <el-form-item label="性别" prop="sex">
          <el-radio-group v-model="form.sex">
            <el-radio :value="0">男</el-radio>
            <el-radio :value="1">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" placeholder="请输入密码" />
        </el-form-item>
        <el-form-item label="角色" prop="roleId">
          <el-select v-model="form.roleId" placeholder="请选择角色">
            <el-option v-for="role in roleList" :key="role.roleId" :label="role.roleName" :value="role.roleId" />
          </el-select>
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
import { onMounted, ref } from "vue";
import { selectUserList, insertUser, selectUserById, updateUser, batchDeleteUser } from "./api.js";
import { ElMessage, ElMessageBox } from "element-plus";
import { getRoleList } from "@/views/system/role/api.js";

const userRef = ref()
const open = ref(false)
const title = ref('新增用户')

// 表单初始数据：每次新增都返回一个新对象，避免多次打开共用同一份引用
const createEmptyForm = () => ({
  userId: null,
  userName: null,
  sex: null,
  password: null,
  roleId: null,
})

const form = ref(createEmptyForm())
//表单校验
const rules = ref({
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ],
  roleId: [
    { required: true, message: '请选择角色', trigger: 'change' }
  ],
})

const handleInsert = () => {
  title.value = '新增用户'
  // 注意：这里不能只靠 userRef.value.resetFields() 清空。
  // 1) vxe-modal 的默认插槽在第一次打开前不会渲染，此时 userRef 还是 undefined，
  //    原来的 nextTick 又写在 open = true 之前，回调先于弹框渲染执行，等于空操作；
  // 2) 弹框关闭后内容不会销毁（destroyOnClose 默认 false），el-form-item 的初始值
  //    是「第一次挂载时」的快照，resetFields 只会还原成那份旧数据，并不等于清空。
  // 所以直接把数据换成一份全新的空表单，保证每次新增弹框都是空的。
  form.value = createEmptyForm()
  open.value = true
}

// 弹框显示后清除上一次的校验提示（show 事件在内容渲染完成后触发，此时 el-form 已挂载）
const handleModalShow = () => {
  userRef.value && userRef.value.clearValidate()
}

const handleUpdate = (row) => {
  const userId = row?.userId ?? ids.value?.[0]
  console.log("userid////", userId);

  if (userId == null) {
    ElMessage.warning('请选择要修改的用户')
    return
  }
  selectUserById(userId).then(res => {
    form.value = res.data
    open.value = true
    title.value = '修改用户'

  })
}

const handleDelete = (row) => {
  const userId = row.userId || ids.value
  console.log("userid////", userId);

  if (userId == null) {
    ElMessage.warning('请选择要删除的用户')
    return
  }
  ElMessageBox.confirm(
    '确认删除选中用户吗？',
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    return batchDeleteUser(userId)
  }).then(() => {
    ElMessage.success('删除成功')
    getList()
  }).catch(() => {
    // 用户点“取消”，或接口失败（失败提示已由 request 拦截器统一弹出）。
    // 这里必须兜住 rejection，否则控制台会报 Uncaught (in promise)
  })
}

const submitForm = () => {

  userRef.value.validate(valid => {

    if (valid) {
      if (form.value.userId != null) {
        updateUser(form.value).then(res => {
          open.value = false
          ElMessage.success('修改成功')
          getList()
        })
      } else {
        insertUser(form.value).then(res => {
          open.value = false
          ElMessage.success('新增成功')
          getList()
        })
      }
    }
  })
}

//默认头像
import defaultAvatar from '@/assets/images/profile.jpg'

//后端路径
const baseUrl = import.meta.env.VITE_APP_BASE_API

//顶部查询表单实例
const queryRef = ref()

//查询参数
const query = ref({
  pageNum: 1,
  pageSize: 10,
  userName: null,
})

//用户列表数据
const userList = ref([])

//当前是否未选中单行
const single = ref(true)

//当前是否未选中多行
const multple = ref(true)

//数据总数
const total = ref(0)

//角色列表数据
const roleList = ref([])

//查询数据
const getList = () => {
  selectUserList(query.value).then(res => {
    userList.value = res.rows
    total.value = res.total
  })
  getRoleList().then(res => {
    roleList.value = res.data
  })
}

//已勾选的id数组
const ids = ref([])

//多选时的触发方法
const handleSelectionChange = (selection) => {
  ids.value = selection.map(item => item.userId)
  single.value = selection.length != 1
  multple.value = !selection.length
}

//搜索按钮
const handleQuery = () => {
  query.value.pageNum = 1
  getList()
}

//重置按钮
const resetQuery = () => {
  queryRef.value.resetFields()
  handleQuery()
}

onMounted(() => {
  getList()
})
</script>

<style scoped></style>