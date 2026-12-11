package com.fast.system.service;

import com.fast.system.model.entity.Menu;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fast.system.model.vo.RouterVo;
import com.fast.system.model.vo.TreeSelect;

import java.util.List;

/**
 * @author lenovo
 * @description 针对表【menu】的数据库操作Service
 * @createDate 2026-12-11 09:59:41
 */
public interface MenuService extends IService<Menu> {

    List<Menu> selectMenuList(Menu menu, Long userId);

    int insertMenu(Menu menu);

    Menu selectMenuById(Long menuId);

    int updateMenu(Menu menu);

    List<Long> selectMenuIdsByRoleId(Long roleId);


    List<TreeSelect> buildMenuTreeSelect(List<Menu> menus);

    List<RouterVo> selectMenuSideRouterByUserId(Long userId);
}
