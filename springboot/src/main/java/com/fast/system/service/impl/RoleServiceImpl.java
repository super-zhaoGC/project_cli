package com.fast.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fast.system.mapper.UserRoleMapper;
import com.fast.system.model.entity.Role;
import com.fast.system.model.entity.UserRole;
import com.fast.system.service.RoleMenuService;
import com.fast.system.service.RoleService;
import com.fast.system.mapper.RoleMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author lenovo
 * @description 针对表【role】的数据库操作Service实现
 * @createDate 2026-12-10 11:17:32
 */
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role>
        implements RoleService {
    @Resource
    private RoleMenuService roleMenuService;
    @Autowired
    private UserRoleMapper userRoleMapper;

    @Override
    @Transactional
    public int updateRole(Role role) {
        roleMenuService.deleteRoleMenuByRoleId(role.getRoleId());
        roleMenuService.insertRoleMenu(role);
        return this.baseMapper.updateById(role);
    }

    @Override
    @Transactional
    public int insertRole(Role role) {
        roleMenuService.insertRoleMenu(role);
        return this.baseMapper.insert(role);
    }

    @Override
    @Transactional
    public int removeRole(Long[] ids) {
        if (ids == null || ids.length == 0) {
            throw new IllegalArgumentException("请选择角色");
        }
        QueryWrapper<UserRole> userRoleQueryWrapper = new QueryWrapper<>();
        userRoleQueryWrapper.in("role_id", List.of(ids));
        List<UserRole> userRoleList = userRoleMapper.selectList(userRoleQueryWrapper);
        if (!userRoleList.isEmpty()) {
            throw new IllegalArgumentException("用户角色关联存在，不能删除");
        }
        roleMenuService.deleteRoleMenuByRoleIds(ids);
        return 0;
    }
}




