package com.fast.system.utils;

import com.fast.system.model.LoginUser;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 安全上下文工具类
 *
 * 职责：
 *   提供一组静态方法，方便在业务代码中随时获取“当前登录用户”的信息，
 *   避免每个地方都重复书写 SecurityContextHolder.getContext().getAuthentication() 这一长串调用。
 *
 * 数据来源：
 *   全部取自 SecurityContextHolder —— Spring Security 用于保存当前请求用户身份的容器。
 *   容器中保存的是 Authentication 对象，而登录用户 LoginUser 作为其主体(principal)被放在里面。
 *   该容器由 JwtAuthenticationTokenFilter 在请求进入业务代码之前填充。
 *
 * 使用前提：
 *   由于上下文是在过滤器中填充的，因此本类的方法只能在请求处理过程中调用，
 *   不能在 Controller 之外的地方（如定时任务 @Scheduled、启动时 @PostConstruct）使用，
 *   那些场景下上下文为空，会抛出 NullPointerException。
 *
 * @author fast
 * @since 1.0
 */
public class SecurityUtils {

    /**
     * 获取当前登录用户
     *
     * 取值链路：
     *   SecurityContextHolder.getContext()      取当前线程绑定的安全上下文
     *   .getAuthentication()                    取上下文中的认证对象
     *   .getPrincipal()                         取认证对象的主体，即登录用户
     *
     * 返回值：
     *   认证成功时返回 LoginUser 对象；
     *   未认证时，Authentication 为 null，会抛出 NullPointerException。
     *   因此在未受保护的接口中调用需要自行判断，或使用下面的 getUserId 之外的判空方式。
     *
     * @return 当前登录的登录用户对象
     */
    public static LoginUser getLoginUser() {
        return (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 获取当前登录用户的用户主键
     *
     * 这是业务代码中使用频率最高的方法：绝大多数"只能操作自己的数据"的场景，
     * 都需要先用它拿到当前用户 ID，再作为查询条件传给 Mapper。
     *
     * 注意：内部调用了 getLoginUser()，因此同样要求当前请求已完成认证，
     *      否则会抛出 NullPointerException。
     *
     * @return 当前登录用户的用户主键
     */
    public static Long getUserId() {
        return getLoginUser().getUserId();
    }
}