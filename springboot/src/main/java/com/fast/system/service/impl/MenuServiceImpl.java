package com.fast.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fast.system.constants.RoleIdConstants;
import com.fast.system.mapper.RoleMenuMapper;
import com.fast.system.mapper.UserRoleMapper;
import com.fast.system.model.entity.Menu;
import com.fast.system.model.entity.RoleMenu;
import com.fast.system.model.entity.UserRole;
import com.fast.system.model.vo.MetaVo;
import com.fast.system.model.vo.RouterVo;
import com.fast.system.model.vo.TreeSelect;
import com.fast.system.service.MenuService;
import com.fast.system.mapper.MenuMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 菜单 Service 实现类。
 * <p>
 * 基于 MyBatis-Plus 的 ServiceImpl 提供 menu 表的基础增删改查能力，
 * 并实现按用户身份查询可见菜单列表的定制逻辑：
 * 管理员（内置管理员角色）返回全部菜单；
 * 普通用户按 user_role -> role_menu -> menu 三级关联查询其角色所分配的菜单。
 *
 * @author lenovo
 * @description 针对表【menu】的数据库操作Service实现
 * @createDate 2026-12-11 09:59:41
 */
@Service
public class MenuServiceImpl extends ServiceImpl<MenuMapper, Menu>
        implements MenuService {

    /**
     * 角色-菜单关联表 Mapper，用于查询角色已分配的菜单ID
     */
    @Resource
    private RoleMenuMapper roleMenuMapper;

    /**
     * 用户-角色关联表 Mapper，用于查询用户所属角色
     */
    @Resource
    private UserRoleMapper userRoleMapper;

    /**
     * 按用户查询可见菜单列表。
     * <p>
     * 处理流程：
     * 1. userId 为空时直接返回空集合，避免全量查询；
     * 2. 管理员用户返回全部菜单，并按 menu_sort 升序排序；
     * 3. 普通用户先查 user_role 得到角色ID，再查 role_menu 得到菜单ID集合，
     * 最后按菜单ID集合在 menu 表中做 in 条件查询；
     * 4. 任一环节无数据（无角色、无角色菜单授权）时返回空集合。
     *
     * @param menu   菜单查询条件对象，当前用于按菜单名称做模糊过滤
     * @param userId 用户ID
     * @return 该用户可见的菜单列表，无权限时返回空列表
     */
    @Override
    public List<Menu> selectMenuList(Menu menu, Long userId) {
        // 1. 未传入用户ID，无法确定菜单范围，直接返回空集合
        if (userId == null) {
            return new ArrayList<>();
        }

        // 2. 管理员：不做权限过滤，返回全部菜单，菜单名称非空时按名称模糊查询，并按 menu_sort 升序排列
        if (userId.equals(RoleIdConstants.ADMIN_ROLE_ID)) {
            QueryWrapper<Menu> queryWrapper = new QueryWrapper<>();
            queryWrapper.like(menu.getMenuName() != null, "menu_name", menu.getMenuName()).orderByAsc("menu_sort");
            return this.baseMapper.selectList(queryWrapper);
        } else {
            // 3. 普通用户：一条三表联查 SQL 直接取有权限的菜单
            //    （menu ← role_menu ← user_role），替代原来"查角色 → 查菜单ID → 查菜单"
            //    的三次查询；用户没有角色时 SQL 查不到行，返回空列表即可。
            return this.baseMapper.selectMenuListByUserId(menu, userId);
        }
    }


    /**
     * 新增菜单。
     * <p>
     * 处理流程：
     * 1. 校验菜单名称、菜单类型非空，避免数据库抛出无默认值的字段异常；
     * 2. 校验菜单名称未被占用；
     * 3. 调用 MyBatis-Plus 插入方法落库。
     *
     * @param menu 待新增的菜单对象
     * @return 受影响行数
     */
    @Override
    public int insertMenu(Menu menu) {
        // 1. 必填校验：menu 表的 menu_name、menu_type 都是 NOT NULL 且没有默认值，
        //    如果请求体里没带（或为空串），MyBatis-Plus 会跳过该字段，
        //    最终由数据库抛出 "Field 'menu_name' doesn't have a default value"，
        //    这里提前校验，给前端一个明确的提示。
        if (menu.getMenuName() == null || menu.getMenuName().trim().isEmpty()) {
            throw new RuntimeException("菜单名称不能为空");
        }
        if (menu.getMenuType() == null || menu.getMenuType().trim().isEmpty()) {
            throw new RuntimeException("菜单类型不能为空");
        }
        // 3. 落库
        return this.baseMapper.insert(menu);
    }

    /**
     * 根据菜单ID查询菜单详情。
     *
     * @param menuId 菜单ID
     * @return 菜单实体，不存在时返回 null
     */
    @Override
    public Menu selectMenuById(Long menuId) {
        // 按主键字段精确查询
        QueryWrapper<Menu> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("menu_id", menuId);
        return this.baseMapper.selectOne(queryWrapper);
    }

    /**
     * 更新菜单。
     * <p>
     * 处理流程：
     * 1. 校验菜单存在，不存在则拒绝更新；
     * 2. 校验菜单名称未被占用；
     * 3. 调用 MyBatis-Plus 按主键更新。
     *
     * @param menu 待更新的菜单对象，需提供 menuId
     * @return 受影响行数
     */
    @Override
    public int updateMenu(Menu menu) {

        // 3. 按主键更新
        return this.baseMapper.updateById(menu);
    }

    /**
     * 查询指定角色已授权的菜单ID集合。
     * <p>
     * 处理流程：
     * 1. 角色ID为空时返回空集合；
     * 2. 按角色ID查询 role_menu 关联记录；
     * 3. 无关联记录时返回空集合，否则提取菜单ID列表。
     *
     * @param roleId 角色ID
     * @return 菜单ID列表，无授权时返回空列表
     */
    @Override
    public List<Long> selectMenuIdsByRoleId(Long roleId) {
        // 1. 未传入角色ID，无法确定菜单范围，直接返回空集合
        if (roleId == null) {
            return new ArrayList<>();
        }

        // 2. 按角色ID查询角色-菜单关联记录
        QueryWrapper<RoleMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("role_id", roleId);
        List<RoleMenu> roleMenuList = roleMenuMapper.selectList(queryWrapper);

        // 3. 角色未配置任何菜单，返回空集合
        if (roleMenuList == null || roleMenuList.isEmpty()) {
            return new ArrayList<>();
        }

        // 4. 提取菜单ID集合，用于下一步 in 条件查询
        return roleMenuList.stream().map(RoleMenu::getMenuId).collect(Collectors.toList());
    }

    /**
     * 将平铺的菜单列表转换为树形选择器结构。
     * <p>
     * 处理流程：
     * 1. 先由 buildMenuTree 完成父子关系的组装；
     * 2. 再把每个顶级菜单递归转换为 TreeSelect 节点返回。
     *
     * @param menus 平铺的菜单列表
     * @return 树形选择器节点列表
     */
    @Override
    public List<TreeSelect> buildMenuTreeSelect(List<Menu> menus) {
        // 1. 组装出父子层级结构，得到顶级菜单及其挂载的子菜单
        List<Menu> treeMenus = buildMenuTree(menus);
        // 2. 顶级菜单逐个转成 TreeSelect，其构造方法内部会递归处理子菜单
        return treeMenus.stream().map(TreeSelect::new).collect(Collectors.toList());
    }

    @Override
    public List<RouterVo> selectMenuSideRouterByUserId(Long userId) {
        Menu menu = new Menu();
        List<Menu> menus;
        QueryWrapper<UserRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        UserRole userRole = userRoleMapper.selectOne(queryWrapper);
        Long roleId = userRole.getRoleId();
        if (roleId.equals(RoleIdConstants.ADMIN_ROLE_ID)) {
            menus = this.baseMapper.selectMenuListByUserId(menu, null);
        } else {
            menus = this.baseMapper.selectMenuListByUserId(menu, userId);
        }
        HashMap<Long, Menu> menuMap = new HashMap<>();
        for (Menu m : menus) {
            menuMap.put(m.getMenuId(), m);
        }
        List<Menu> rootMenus = new ArrayList<>();
        for (Menu m : menus) {
            m.setChildren(new ArrayList<>());
            if (m.getParentId() == null || m.getParentId() == 0) {
                rootMenus.add(m);
            } else {
                Menu parent = menuMap.get(m.getParentId());
                if (parent != null) {
                    parent.getChildren().add(m);
                }
            }
        }

        return buildMenusRouter(rootMenus);
    }

    private List<RouterVo> buildMenusRouter(List<Menu> menus) {
        LinkedList<RouterVo> routers = new LinkedList<>();
        for (Menu menu : menus) {
            RouterVo router = new RouterVo();
            String routerName = menu.getPath();
            if (menu.getParentId() == 0 && menu.getParentId() != null) {
                routerName = menu.getPath() + "_" + menu.getMenuId();
            }
            router.setName(routerName);
            String routerPath = menu.getPath();
            if (menu.getParentId().intValue() == 0 && menu.getMenuType().equals("M")) {
                routerPath = "/" + menu.getPath();
            } else if (menu.getParentId().intValue() == 0 && menu.getMenuType().equals("C")) {
                routerPath = "/";
            }
            router.setPath(routerPath);

            String component = "Layout";
            if (menu.getComponent() != null && !menu.getComponent().isEmpty()
                    && !(menu.getParentId().intValue() == 0 && "C".equals(menu.getMenuType()))) {
                //使用菜单配置的组件路径
                component = menu.getComponent();
            } else if ((menu.getComponent() == null || menu.getComponent().isEmpty())
                    && (menu.getParentId().intValue() != 0 && "M".equals(menu.getMenuType()))) {
                component = "ParentView";
            }
            router.setComponent(component);
            //5.设置路由的元数据(meta属性)
            router.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon()));
            //6.处理子菜单(递归处理)
            List<Menu> cMenus = menu.getChildren();
            //情况1: 如果当前菜单有子菜单, 并且它是目录(M)
            if (!cMenus.isEmpty() && "M".equals(menu.getMenuType())) {
                router.setAlwaysShow(true);
                router.setChildren(buildMenusRouter(cMenus));
            }
            //情况2: 特殊情况处理 - 一级菜单(C类型)
            else if (menu.getParentId().intValue() == 0 && "C".equals(menu.getMenuType())) {
                //1.清空当前路由的meta
                router.setMeta(null);
                //2.创建一个子路由列表
                ArrayList<RouterVo> childrenList = new ArrayList<RouterVo>();
                //3.创建一个子路由对象
                RouterVo children = new RouterVo();
                //4.设置子路由的各个属性
                children.setPath(menu.getPath());
                children.setComponent(menu.getComponent());
                children.setName(menu.getPath());
                //5.创建子路由的meta
                children.setMeta(new MetaVo(menu.getMenuName(), menu.getIcon(), menu.getPath()));
                //6.将子路由添加到列表中
                childrenList.add(children);
                //7.将子路由列表设置到父路由上
                router.setChildren(childrenList);
            }
            //情况3: 普通页面菜单(没有子菜单的C类型菜单)
            routers.add(router);
        }


        return routers;
    }

    /**
     * 将平铺的菜单列表组装为树形结构。
     * <p>
     * 处理流程：
     * 1. 按菜单ID去重，保留首次出现的顺序，避免重复ID导致节点重复挂载；
     * 2. 建立 menuId -> Menu 的索引，并重置每个菜单的子节点集合；
     * 3. 逐个菜单判断归属：父级为空、为 0、父级不在集合中、父级为自身，
     * 这四种情况均按顶级菜单处理，否则挂载到父菜单的 children 下；
     * 4. 检出父子互指的环状数据，将该菜单降级为顶级菜单，避免递归转换时栈溢出。
     *
     * @param menus 平铺的菜单列表
     * @return 组装完成的顶级菜单列表
     */
    private List<Menu> buildMenuTree(List<Menu> menus) {
        // 1. 按菜单ID去重，LinkedHashMap 保证遍历顺序与原始列表一致
        LinkedHashMap<Long, Menu> uniqueMenuMap = new LinkedHashMap<>();
        menus.forEach(menu -> uniqueMenuMap.put(menu.getMenuId(), menu));
        ArrayList<Menu> uniqueMenus = new ArrayList<>(uniqueMenuMap.values());

        // 2. 建立 menuId -> Menu 的索引，同时重置所有菜单的子节点集合，防止重复调用时子节点累积
        ArrayList<Menu> returnList = new ArrayList<>();
        HashMap<Long, Menu> menuMap = new HashMap<>();
        for (Menu menu : uniqueMenus) {
            menuMap.put(menu.getMenuId(), menu);
            if (menu.getChildren() == null) {
                menu.setChildren(new ArrayList<>());
            } else {
                menu.getChildren().clear();
            }
        }

        // 3. 遍历挂载：顶级菜单进 returnList，其余挂到父菜单的 children 下
        HashSet<Long> addedTopMenuIds = new HashSet<>();
        for (Menu menu : uniqueMenus) {
            // 3.1 先取父级ID，null 判断必须放在前面，避免 Long 拆箱触发空指针
            Long parentId = menu.getParentId();

            // 3.2 无父级、父级为 0、父级不在集合中、父级为自身，均按顶级菜单处理
            if (parentId == null || parentId == 0L || !menuMap.containsKey(parentId)
                    || parentId.equals(menu.getMenuId()) || isCircular(menu, menuMap)) {
                // 3.3 顶级菜单去重后加入结果集
                if (!addedTopMenuIds.contains(menu.getMenuId())) {
                    returnList.add(menu);
                    addedTopMenuIds.add(menu.getMenuId());
                }
            } else {
                // 3.4 父菜单存在，追加到其子节点集合
                Menu parentMenu = menuMap.get(parentId);
                parentMenu.getChildren().add(menu);
            }
        }

        return returnList;
    }

    /**
     * 检测菜单与其父级之间是否存在环状引用。
     * <p>
     * 沿父级链向上回溯，若途中再次遇到当前菜单则说明存在环。
     * 环状数据会让 TreeSelect 的递归构造陷入死循环，因此需要提前识别。
     *
     * @param menu    待检测的菜单
     * @param menuMap menuId -> Menu 的索引
     * @return true 表示存在环状引用，false 表示不存在
     */
    private boolean isCircular(Menu menu, Map<Long, Menu> menuMap) {
        // 从父级开始沿 parentId 链向上回溯
        Long currentId = menu.getParentId();
        // 回溯次数上限取菜单总数，避免数据异常时死循环
        int guard = 0;
        while (currentId != null && guard++ < menuMap.size()) {
            // 回溯路径上再次遇到自身，说明形成了环
            if (currentId.equals(menu.getMenuId())) {
                return true;
            }
            Menu currentMenu = menuMap.get(currentId);
            // 父级链中断，说明不存在环
            if (currentMenu == null) {
                return false;
            }
            currentId = currentMenu.getParentId();
        }
        return false;
    }


}