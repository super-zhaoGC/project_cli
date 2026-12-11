package com.fast.system.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * MyBatis-Plus 字段自动填充处理器。
 *
 * <p>数据库表 user 的 create_time / update_time 只有 DEFAULT now()，并没有
 * ON UPDATE CURRENT_TIMESTAMP，所以“更新头像”这类只改个别字段的 UPDATE
 * 不会让 update_time 自动变化。这里在应用层补齐：</p>
 *
 * <ul>
 *   <li>insert：createTime、updateTime 都填当前时间</li>
 *   <li>update：updateTime 填当前时间</li>
 * </ul>
 *
 * <p>配合实体字段上的 {@code @TableField(fill = ...)} 生效：
 * createTime 用 FieldFill.INSERT，updateTime 用 FieldFill.INSERT_UPDATE。</p>
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        Date now = new Date();
        this.strictInsertFill(metaObject, "createTime", Date.class, now);
        this.strictInsertFill(metaObject, "updateTime", Date.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", Date.class, new Date());
    }
}
