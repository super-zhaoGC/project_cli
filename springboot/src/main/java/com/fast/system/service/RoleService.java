package com.fast.system.service;

import com.fast.system.model.entity.Role;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @author lenovo
 * @description 针对表【role】的数据库操作Service
 * @createDate 2026-12-10 11:17:32
 */
public interface RoleService extends IService<Role> {

    int updateRole(Role role);

    int insertRole(Role role);

    int removeRole(Long[] ids);
}
