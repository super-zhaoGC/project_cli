package com.fast.system.controller;

import com.fast.system.model.AjaxResult;
import com.fast.system.model.entity.Menu;
import com.fast.system.model.vo.RouterVo;
import com.fast.system.model.vo.TreeSelect;
import com.fast.system.service.MenuService;
import com.fast.system.utils.SecurityUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/menu")
public class MenuController extends BaseController {
    @Resource
    private MenuService menuService;

    @GetMapping("/list")
    public AjaxResult selectMenuList(Menu menu) {
        Long userId = SecurityUtils.getUserId();
        List<Menu> menuList = menuService.selectMenuList(menu, userId);
        return AjaxResult.success(menuList);
    }

    @PostMapping("/insert")
    public AjaxResult insertMenu(@RequestBody Menu menu) {
        return toAjax(menuService.insertMenu(menu));
    }

    @GetMapping("/byMenuId/{menuId}")
    public AjaxResult selectMenuById(@PathVariable Long menuId) {
        Menu menu = menuService.selectMenuById(menuId);
        return success(menu);
    }

    @PutMapping("/update")
    public AjaxResult updateMenu(@RequestBody Menu menu) {
        int rows = menuService.updateMenu(menu);
        return toAjax(rows);
    }

    @DeleteMapping("/delete/{menuId}")
    public AjaxResult deleteMenu(@PathVariable Long menuId) {
        boolean result = menuService.removeById(menuId);
        if (result) {
            return success();
        } else {
            return error("删除失败");
        }
    }

    /**
     * 获取角色对应的菜单树ID
     *
     * @return 菜单树ID列表
     */
    @GetMapping("/roleSelectTree/{roleId}")
    public AjaxResult roleSelectTree(@PathVariable Long roleId) {
        List<Long> menuIds = menuService.selectMenuIdsByRoleId(roleId);
        AjaxResult ajax = AjaxResult.success();
        ajax.put("checkedIds", menuIds);
        List<Menu> menus = menuService.selectMenuList(new Menu(), SecurityUtils.getUserId());
        List<TreeSelect> treeSelectList = menuService.buildMenuTreeSelect(menus);
        ajax.put("menus", treeSelectList);
        return ajax;
    }

    @GetMapping("/getRouters")
    public AjaxResult getRouters() {
        Long userId = SecurityUtils.getUserId();
        List<RouterVo> routerVoList = menuService.selectMenuSideRouterByUserId(userId);
        return AjaxResult.success(routerVoList);
    }

}
