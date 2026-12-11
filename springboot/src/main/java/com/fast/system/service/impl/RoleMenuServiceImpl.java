package com.fast.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fast.system.model.entity.Role;
import com.fast.system.model.entity.RoleMenu;
import com.fast.system.service.RoleMenuService;
import com.fast.system.mapper.RoleMenuMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author lenovo
 * @description 针对表【role_menu】的数据库操作Service实现
 * @createDate 2026-12-11 10:15:15
 */
@Service
public class RoleMenuServiceImpl extends ServiceImpl<RoleMenuMapper, RoleMenu>
        implements RoleMenuService {

    @Override
    public int insertRoleMenu(Role role) {
        ArrayList<RoleMenu> list = new ArrayList<>();
        for (Long menuId : role.getMenuIds()) {
            RoleMenu roleMenu = new RoleMenu();
            roleMenu.setRoleId(role.getRoleId());
            roleMenu.setMenuId(menuId);
            list.add(roleMenu);
        }
        this.baseMapper.insert(list);
        return list.size();
    }

    @Override
    public int deleteRoleMenuByRoleId(Long roleId) {
        QueryWrapper<RoleMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("role_id", roleId);
        return this.baseMapper.delete(queryWrapper);
    }

    @Override
    public int deleteRoleMenuByRoleIds(Long[] ids) {
        QueryWrapper<RoleMenu> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("role_id", List.of(ids));
        return this.baseMapper.delete(queryWrapper);

    }
}




