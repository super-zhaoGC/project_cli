// 引入 Pinia 的 defineStore，用于定义「动态路由」状态仓库
import { defineStore } from 'pinia'
// 引入后端接口：获取当前登录用户有权限访问的菜单/路由数据
import { getRouters } from '@/views/system/menu/api'
// 引入静态常量路由（登录、注册、首页、系统管理等无需鉴权的部分）
import { constantRoutes } from '@/router'

// 使用 Vite 的 import.meta.glob 预编译 src/views 下所有 .vue 组件，
// 得到一个「相对路径 -> 异步加载函数」的映射表。
// 这里不用 eager:true，是为了按需加载（配合路由懒加载，避免把所有页面打进首屏包）。
const modules = import.meta.glob('../../views/**/*.vue')

// 特殊组件映射表：这些组件名不会以真实文件路径的形式存进菜单表，
// 而是通过约定好的名称（如 "Layout"）在代码里直接映射到对应组件
const specialComponents = {
    // Layout：所有一级菜单的父级容器（侧边栏 + 头部 + 内容区）
    Layout: () => import('@/views/layout/index.vue'),
    // ParentView: () => import('@/views/components/ParentView/index.vue'), // 项目里还没有这个组件
}

/**
 * 根据菜单表里的 component 字段加载对应的页面组件
 * @param {string} view 组件相对路径，如 "system/user/index"（相对 src/views 目录，不带 .vue 后缀）
 * @returns {Function|undefined} 组件的异步加载函数；找不到时返回 undefined
 */
const loadView = (view) => {
    // component 为空时直接返回，避免拼出 "../../views/undefined.vue"
    if (!view) return undefined
    // 拼出与 glob 映射表一致的 key（glob 的 key 就是相对路径字符串）
    const target = `../../views/${view}.vue`
    // 映射表里没有这个 key，说明菜单表里写的路径和实际文件对不上
    if (!modules[target]) {
        // 用 warn 而不是 throw：单个菜单配错不应该让整个系统白屏
        console.warn(`[routerStore] 找不到组件: ${view}，请检查菜单表 component 字段`)
        return undefined
    }
    // 命中则返回懒加载函数，交给 vue-router 在真正跳转时才加载
    return modules[target]
}

/**
 * 递归处理后端返回的路由数据：把字符串形式的 component 转换成真正的组件加载函数
 * @param {Array} routes 后端返回的路由数组（树形结构）
 * @returns {Array} 处理后的路由数组
 */
const convertToRouters = (routes = []) => routes.map(route => {
    // 浅拷贝一份，避免直接修改后端返回的原始数据（Pinia 会对 state 做响应式追踪）
    const item = { ...route }
    const comp = route.component
    // component 为字符串时才需要转换；已经是函数（常量路由）则原样保留
    item.component = typeof comp === 'string'
        // 先匹配特殊组件（Layout 等），匹配不到再按文件路径去 views 目录里找
        ? (specialComponents[comp] || loadView(comp))
        : comp
    // 存在非空 children 时递归处理子路由
    if (Array.isArray(route.children) && route.children.length > 0) {
        item.children = convertToRouters(route.children)
    } else {
        // 没有子路由就删掉该字段：
        // 1. 避免空数组让 SidebarItem 渲染出空的折叠菜单；
        // 2. 避免 vue-router 把空 children 当成嵌套路由处理产生警告
        delete item.children
    }
    return item
})

// 定义路由状态仓库（仓库 id 为 'router'）
const useRouteStore = defineStore('router', {
    // 仓库初始数据（state）
    state: () => ({
        // 本次从后端拉取并转换后的动态路由（常用于 router.addRoute 动态注册）
        routes: [],
        // 侧边栏用：常量路由 + 动态路由，渲染菜单树
        sideBarRoutes: [],
        // 是否已经拉取过路由，防止刷新页面时重复请求后端
        loaded: false,
    }),
    // 仓库的动作方法（actions）
    actions: {
        // 保存动态路由到仓库
        setRoutes(routes) { this.routes = routes },
        // 保存侧边栏路由（常量 + 动态）到仓库
        setSideBarRoutes(routes) { this.sideBarRoutes = routes },
        /**
         * 拉取后端路由 -> 转换组件 -> 写入仓库
         * @returns {Promise<Array>} 转换后的动态路由数组
         */
        async generateRoutes() {
            // 调用后端接口获取当前用户有权限的路由树
            const res = await getRouters()
            // 兼容后端返回结构异常的情况，拿不到数组就按空数组处理
            const routerData = Array.isArray(res.data) ? res.data : []
            // 把字符串 component 递归替换成组件加载函数
            const dynamicRoutes = convertToRouters(routerData)
            // 存入动态路由
            this.setRoutes(dynamicRoutes)
            // 侧边栏 = 常量路由（首页、系统管理等）+ 动态路由
            this.setSideBarRoutes([...constantRoutes, ...dynamicRoutes])
            // 打上"已加载"标记，后续判断可跳过重复请求
            this.loaded = true
            // 返回动态路由，方便调用方继续做 router.addRoute 等操作
            return dynamicRoutes
        },
    },
})

// 导出路由状态仓库
export default useRouteStore