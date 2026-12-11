package com.fast.system.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

/**
 *
 * @TableName user
 */
@TableName(value = "user")
@Data
public class User implements Serializable {
    /**
     * 用户ID
     */
    @TableId(type = IdType.AUTO)
    private Long userId;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 用户性别(0男 1女)
     */
    private Integer sex;

    /**
     * 用户头像
     */
    private String avatar;

    /**
     * 密码
     */
    private String password;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

    /**
     * 角色ID（非 user 表字段）。
     *
     * <p>user 与 role 是多对多关系，关联关系存放在 user_role 表中，
     * user 表并没有 role_id 列，因此必须标 @TableField(exist = false)，
     * 否则 MyBatis-Plus 会把 roleId 拼进 SELECT/INSERT，报
     * "Unknown column 'role_id' in 'field list'"。</p>
     */
    @TableField(exist = false)
    private Long roleId;

    @TableField(exist = false)
    private String roleName;
}