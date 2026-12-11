package com.fast.system.constants;

/**
 * 系统内置角色 ID 常量。
 *
 * 集中维护 role 表中预置角色的主键值，避免在业务代码里直接书写魔法数字，
 * 便于统一调整角色主键或新增内置角色。
 *
 * 使用示例：
 *   if (RoleIdConstants.ADMIN_ROLE_ID.equals(user.getRoleId())) {
 *       // 管理员专属逻辑
 *   }
 *
 * 注意：这里只约定 role 表中内置角色的固定 ID，自定义角色仍需以数据库实际值为准。
 *
 * @author fast
 * @since 1.0
 */
public class RoleIdConstants {

    /**
     * 管理员角色 ID，对应 role 表中 role_id = 1 的内置管理员角色。
     *
     * 该角色拥有系统最高权限，通常用于角色校验、越权判断等场景。
     */
    public static final Long ADMIN_ROLE_ID = 1L;

    /**
     * 普通用户角色 ID，对应 role 表中 role_id = 2 的内置普通用户角色。
     *
     * 新注册用户默认分配该角色。
     */
    public static final Long USER_ROLE_ID = 2L;
}