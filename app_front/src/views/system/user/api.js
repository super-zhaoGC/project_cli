import request from '@/utils/request'

const selectUserList = (params) => {
  return request({
    url: '/system/user/selectUserList',
    method: 'get',
    params: params
  })
}

const insertUser = (data) => {
  return request({
    url: '/system/user/insert',
    method: 'post',
    data: data
  })
}

const selectUserById = (id) => {
  return request({
    url: '/system/user/byUserId/' + id,
    method: 'get'
  })
}

const updateUser = (data) => {
  return request({
    url: '/system/user/update',
    method: 'put',
    data: data
  })
}

const batchDeleteUser = (ids) => {
  return request({
    url: '/system/user/delete/' + ids,
    method: 'delete'
  })
}

export { selectUserList, insertUser, selectUserById, updateUser, batchDeleteUser }
