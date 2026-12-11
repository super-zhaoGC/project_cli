import { createRouter, createWebHistory } from 'vue-router'


import Layout from '@/views/layout'


const constantRoutes = [
  {
    path: "/login",
    component: () => import('@/views/login/index.vue'),
    hidden: true,
    meta: {
      title: '登录'
    }
  },
  {
    path: "/register",
    component: () => import('@/views/register/index.vue'),
    hidden: true,
    meta: {
      title: '注册'
    }
  },
  {
    path: '/',
    component: Layout,
    redirect: 'index',
    children: [
      {
        path: 'index',
        name: 'index',
        component: () => import('@/views/system/index.vue'),
        meta: {
          title: '首页',
          icon: '首页'
        },
      }
    ]
  },
  // {
  //   path: '/system',
  //   component: Layout,  
  //   children: [
  //     {
  //       path: 'user',
  //       component: () => import('@/views/system/user/index'),
  //     },
  //     {
  //       path: 'role',
  //       component: () => import('@/views/system/role/index'),
  //     },
  //     {
  //       path: 'menu',
  //       component: () => import('@/views/system/menu/index'),
  //     },
  //   ]
  // },
  {
    path: '/user',
    component: Layout,
    hidden: true, // 不会在侧边菜单中显示
    children: [
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/profile/index.vue'),
        meta: {
          title: '个人中心'
        },
      }
    ]
  },
  // 通配路由：必须放在数组最后
  // 作用：让 constantRoutes 能匹配任意路径，刷新 /system/xxx 这类动态路由页面时，
  // 第一次 resolve 不会再报 [VUE_ROUTER_R0004] No match found；
  // 守卫随后会 addRoute 注册真实路由并重新导航过去。
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    hidden: true,
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: constantRoutes,
  scrollBehavior: (to, from, savedPosition) => {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  }
})

// 具名导出给 routerStore 用（常量路由），默认导出给 main.js / permission.js 用
export { router, constantRoutes }

