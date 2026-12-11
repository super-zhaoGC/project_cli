package com.fast.system.mapper;

import com.fast.system.model.entity.Menu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author lenovo
 * @description 针对表【menu】的数据库操作Mapper
 * @createDate 2026-12-11 09:59:41
 * @Entity com.fast.system.model.entity.Menu
 */
public interface MenuMapper extends BaseMapper<Menu> {

    /**
     * 按用户ID查询其可见的菜单列表（menu → role_menu → user_role 三表联查）。
     *
     * <p>多表联查 MyBatis-Plus 本身不提供 Wrapper 支持，仍然走 MyBatis 的 XML：
     * 接口方法 + XML 里的 &lt;select&gt;，两者通过「namespace = 接口全限定名 + id = 方法名」绑定。</p>
     *
     * <p>参数用 {@code @Param} 命名，XML 里就能用 {@code #{userId}}、{@code #{menu.menuName}} 取值。
     * 不要再用 {@code parameterType="Menu"} 那种单参数写法：Menu 实体里没有 userId 字段，
     * {@code #{userId}} 会报 "There is no getter for property named 'userId'"。</p>
     *
     * @param menu   菜单查询条件（当前只用 menuName 做模糊匹配）
     * @param userId 用户ID，为空时 SQL 不追加用户条件
     * @return 该用户可见的菜单列表，按 menu_sort 升序
     */
    List<Menu> selectMenuListByUserId(@Param("menu") Menu menu, @Param("userId") Long userId);
}
