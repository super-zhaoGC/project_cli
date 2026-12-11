package com.fast.system.service;

import com.fast.system.model.entity.Role;
import com.fast.system.model.entity.RoleMenu;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @author lenovo
 * @description 针对表【role_menu】的数据库操作Service
 * @createDate 2026-12-11 10:15:15
 */
public interface RoleMenuService extends IService<RoleMenu> {
    int insertRoleMenu(Role role);

    int deleteRoleMenuByRoleId(Long roleId);

    int deleteRoleMenuByRoleIds(Long[] ids);
}
