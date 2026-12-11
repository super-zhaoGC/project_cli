package com.fast.system.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 前端动态路由对象。
 *
 * 采用与前端路由配置一致的层级结构描述一个可访问的页面：
 * name 为路由名称，path 为访问路径，component 为对应的组件地址，
 * meta 承载展示用的元信息，children 递归描述子路由。
 *
 * 类上标注 NON_NULL，序列化时自动忽略为 null 的字段，
 * 避免前端拿到大量无意义的空属性，减少无效的数据传输。
 *
 * @author fast
 * @since 1.0
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RouterVo {

    /** 路由名称，用于 keep-alive 缓存与权限标识，通常取菜单名称 */
    private String name;

    /** 路由访问路径，对应菜单的 path 字段 */
    private String path;

    /** 路由对应的前端组件地址，对应菜单的 component 字段 */
    private String component;

    /**
     * 是否总是显示根菜单。
     *
     * 为 true 时，即使父菜单下只有一个子菜单，父菜单本身也会作为一级菜单显示；
     * 为 false 或为 null 时，前端会在只有一个子菜单时将父菜单折叠掉。
     */
    private Boolean alwaysShow;

    /** 路由元信息，包含标题、图标与路径等展示型属性 */
    private MetaVo meta;

    /** 子路由列表，菜单层级通过该字段递归嵌套 */
    private List<RouterVo> children;
}