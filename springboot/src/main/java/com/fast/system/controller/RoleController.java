package com.fast.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fast.system.mapper.RoleMapper;
import com.fast.system.mapper.UserRoleMapper;
import com.fast.system.model.AjaxResult;
import com.fast.system.model.common.TableDataInfo;
import com.fast.system.model.entity.Role;
import com.fast.system.model.entity.UserRole;
import com.fast.system.service.RoleService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/role")
public class RoleController extends BaseController {
    @Resource
    private RoleMapper roleMapper;

    @Autowired
    private RoleService roleService;

    @GetMapping("/list")
    public AjaxResult getRoleList() {
        QueryWrapper<Role> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("role_id");
        return success(roleMapper.selectList(queryWrapper));
    }

    @GetMapping("/page")
    public TableDataInfo getRolePage(Role role) {
        startPage();
        QueryWrapper<Role> queryWrapper = new QueryWrapper<>();
        queryWrapper.like(role.getRoleName() != null && !role.getRoleName().trim().isEmpty(), "role_name", role.getRoleName());
        List<Role> roleList = roleMapper.selectList(queryWrapper);
        return getDataTable(roleList);
    }

    @GetMapping("/detail/{roleId}")
    public AjaxResult getRoleDetail(@PathVariable Long roleId) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            return error("角色不存在");
        }
        return success(role);
    }

    @PostMapping("/insert")
    public AjaxResult insertRole(@RequestBody Role role) {
        return toAjax(roleService.insertRole(role));
    }

    /**
     * 更新角色和权限
     *
     * @param role
     * @return
     */
    @PutMapping("/update")
    public AjaxResult updateRole(@RequestBody Role role) {

        return toAjax(roleService.updateRole(role));
    }

    @DeleteMapping("/delete/{ids}")
    public AjaxResult deleteRole(@PathVariable Long[] ids) {
        return toAjax(roleService.removeRole(ids));
    }
}
