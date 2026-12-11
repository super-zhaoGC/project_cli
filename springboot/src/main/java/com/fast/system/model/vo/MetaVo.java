package com.fast.system.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 前端路由元信息对象。
 *
 * 用于描述一个菜单路由的展示信息，包含标题、图标与访问路径，
 * 通常作为路由对象中的 meta 节点返回给前端，
 * 前端据此渲染菜单名称、菜单图标并拼接路由跳转地址。
 *
 * @author fast
 * @since 1.0
 */
@Data
@NoArgsConstructor
public class MetaVo {

    /** 路由标题，对应菜单名称，用于前端菜单展示 */
    private String title;

    /** 路由图标，对应菜单图标类名或图标路径 */
    private String icon;

    /** 路由访问路径，对应菜单的 path 字段 */
    private String path;

    /**
     * 构造仅包含标题与图标的路由元信息。
     *
     * 适用于不需要携带路径的场景，此时 path 保持为 null。
     *
     * @param title 路由标题
     * @param icon  路由图标
     */
    public MetaVo(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }

    /**
     * 构造包含标题、图标与路径的路由元信息。
     *
     * @param title 路由标题
     * @param icon  路由图标
     * @param path  路由访问路径
     */
    public MetaVo(String title, String icon, String path) {
        this.title = title;
        this.icon = icon;
        this.path = path;
    }

}