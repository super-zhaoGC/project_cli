import request from '@/utils/request'

const selectMenuList=(query)=>{
    return request({
        url:'/system/menu/list',
        method:'get',
        params:query
    })
}

const createMenu=(data)=>{
    return request({
        url:'/system/menu/insert',
        method:'post',
        data:data
    })
}

const selectMenuByMenuId=(menuId)=>{
    return request({
        url:'/system/menu/byMenuId/'+menuId,
        method:'get',
    })
}

const updateMenu=(data)=>{
    return request({
        url:'/system/menu/update',
        method:'put',
        data:data
    })
}

const deleteMenu=(menuId)=>{
    return request({
        url:'/system/menu/delete/'+menuId,
        method:'delete',
    })
}

const getMenuTree=()=>{
    return request({
        url:'/system/menu/tree',
        method:'get',
    })
}

const selectRoleMenuTree=(roleId)=>{
    return request({
        url:'/system/menu/roleSelectTree/'+roleId,
        method:'get',
    })
}

const getRouters=()=>{
    return request({
        url:'/system/menu/getRouters',
        method:'get',
    })
}


export  {
    selectMenuList,
    createMenu,
    selectMenuByMenuId,
    updateMenu,
    deleteMenu,
    selectRoleMenuTree,
    getMenuTree,
    getRouters
}
