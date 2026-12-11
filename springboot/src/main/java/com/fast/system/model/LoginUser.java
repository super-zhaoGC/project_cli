package com.fast.system.model;

import com.fast.system.model.entity.User;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * 登录用户主体类。
 * <p>
 * 本类实现了 Spring Security 的 {@link UserDetails} 接口，是系统在"已认证"状态下
 * 所持有的用户身份载体。Spring Security 的所有认证流程（{@code UserDetailsService}、
 * {@code AuthenticationProvider}、{@code SecurityContext}）都以该接口为统一契约，
 * 因此登录成功后需要把查询到的用户包装成本类，再交给框架保管。
 * <p>
 * 与直接使用 {@link User} 的区别在于：{@code User} 是纯粹的数据库实体，
 * 只表达"用户有哪些字段"；而本类额外承载了登录态特有的信息
 * （用户 ID、登录时间、令牌过期时间），并且对外屏蔽了实体的完整字段，
 * 只通过 {@link #getUsername()} 与 {@link #getPassword()} 暴露身份要素，
 * 以降低敏感数据意外泄漏的风险。
 * <p>
 * 在本项目的 JWT 无状态认证方案中，本类通常有两种使用方式：
 * <p>
 * 1. 登录阶段 —— 校验密码通过后，将本对象写入 {@code SecurityContext}
 * 2. 请求阶段 —— 过滤器解析出令牌后，重新组装本对象并放入
 * {@code SecurityContext}，供后续的权限注解判定使用
 * <p>
 * 注意：本类由 Lombok 的 {@code @Data} 生成 getter/setter，
 * 且 {@link UserDetails} 继承自 {@link java.io.Serializable}，
 * 因此本对象可被序列化后存入 Redis 等外部存储（配合 {@code @NoArgsConstructor}
 * 便于反序列化还原）。
 *
 * @author fast
 * @since 1.0
 */
@Data
@NoArgsConstructor
public class LoginUser implements UserDetails {

    /**
     * 用户主键 ID。
     * <p>
     * 与 {@link #user} 中的 {@code User#getUserId()} 内容一致，单独冗余一份是为了
     * 在不反序列化完整用户对象的情况下快速定位用户，同时便于把 ID 直接写入 JWT 载荷。
     */
    private Long userId;

    /**
     * 登录时间戳（毫秒）。
     * <p>
     * 记录本次登录发生的时刻，用于后续统计登录次数、活跃时长、
     * 以及配合 {@link #expireTime} 判断令牌是否过期。
     * <p>
     * 注意：该字段需要在登录成功、签发令牌时赋值，当前构造函数并未设置，
     * 使用前请确认已被正确填充。
     */
    private Long loginTime;

    /**
     * 令牌过期时间戳（毫秒）。
     * <p>
     * 表示本次登录生成的 JWT 在什么时刻失效，一般由登录时间加上
     * {@code token.expireTime}（分钟数）计算得出。
     */
    private Long expireTime;

    /**
     * 用户实体。
     * <p>
     * 保存用户的完整信息（用户名、密码、头像、性别等）。
     * 本类作为 Spring Security 的登录主体，最终只对外暴露
     * {@link #getUsername()} 与 {@link #getPassword()} 两个身份要素。
     */
    private User user;

    /**
     * 构造一个登录用户对象。
     * <p>
     * 用于登录成功后组装当前会话所对应的用户信息。
     *
     * @param userId 用户主键 ID
     * @param user   用户实体，不能为 {@code null}，否则后续调用
     *               {@link #getUsername()} 或 {@link #getPassword()} 会抛出空指针异常
     */
    public LoginUser(Long userId, User user) {
        this.userId = userId;
        this.user = user;
    }

    /**
     * 返回当前用户所拥有的权限列表。
     * <p>
     * 这是 {@link UserDetails} 约定的三大抽象方法之一，用于告诉 Spring Security
     * "这个用户拥有哪些权限"。权限通常以角色或权限字符串的形式存放，例如：
     * <p>
     * - {@code ROLE_ADMIN} —— 角色，前端据此判断是否为管理员
     * - {@code system:user:list} —— 细粒度权限标识，配合 {@code @PreAuthorize} 使用
     * <p>
     * 注意：本方法返回空集合，表示该用户没有任何权限。
     * 若后续开启 {@code @EnableMethodSecurity} 并在接口上使用
     * {@code @PreAuthorize("hasRole('admin')")}，所有请求都会被拒绝。
     * 需要真实权限时，应改为返回从数据库加载的角色/权限集合。
     *
     * @return 用户权限集合，当前实现为空集合
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.emptyList();
    }

    /**
     * 返回用户的密码（密文）。
     * <p>
     * 从持有的 {@link #user} 中取出密码字段，供 Spring Security
     * 在登录时与前端提交的密码做比对。返回的应当是数据库中存储的加密后的密码，
     * 而不是明文。
     *
     * @return 用户的加密密码
     */
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    /**
     * 返回用户的登录名。
     * <p>
     * 供 Spring Security 在登录认证及记录审计日志时标识当前用户。
     *
     * @return 用户名
     */
    @Override
    public String getUsername() {
        return user.getUserName();
    }
}