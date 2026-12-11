package com.fast.system.model.vo;

import com.fast.system.model.entity.Menu;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 树形选择器节点对象。
 *
 * 用于向前端返回 id / label / children 三段式结构的树形数据，
 * 常见于菜单树、角色授权菜单树等场景。
 *
 * 通过构造方法接收 Menu 实体并递归转换其子菜单集合，
 * 转换后仅保留 id（菜单ID）、label（菜单名称）与子节点列表，
 * 不暴露 Menu 中的路径、组件、图标等展示型字段。
 *
 * @author fast
 * @since 1.0
 */
@Data
public class TreeSelect {

    /** 节点ID，对应 Menu 的 menuId */
    private Long id;

    /** 节点显示名称，对应 Menu 的 menuName */
    private String label;

    /** 子节点列表，无子节点时为空集合 */
    private List<TreeSelect> children;

    /**
     * 由菜单实体构造树形节点。
     *
     * 处理流程：
     *   1. 取出菜单ID作为节点ID、菜单名称作为节点显示名；
     *   2. 遍历菜单的子菜单集合，对每个子菜单递归调用本构造方法，
     *      最终将扁平化的子节点列表挂载到当前节点的 children 上。
     *
     * @param menu 待转换的菜单实体，其 children 由上游服务层组装完毕
     */
    public TreeSelect(Menu menu){
        // 1. 映射节点自身属性：ID 与显示名称
        this.id=menu.getMenuId();
        this.label=menu.getMenuName();

        // 2. 递归转换子菜单，方法引用 TreeSelect::new 等价于 item -> new TreeSelect(item)
        this.children=menu.getChildren().stream().map(TreeSelect::new).collect(Collectors.toList());
    }
}