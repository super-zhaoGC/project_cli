package com.fast.system.configure;


import com.fast.system.model.LoginUser;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

/**
 * JWT 令牌认证过滤器
 *
 * 职责：
 *   在请求进入业务代码之前，把请求头中的 JWT 令牌还原成登录用户，
 *   并将其包装成 Spring Security 认可的认证对象放入 SecurityContext，
 *   使得后续的权限注解（如 @PreAuthorize）与业务代码都能知道"当前是谁在访问"。
 *
 * 工作位置：
 *   本类继承自 OncePerRequestFilter，是 Servlet 规范中的过滤器，
 *   由 Spring Security 装配进过滤器链后，会在每个请求上执行一次。
 *   它的执行时机早于 Controller，用于在请求入口处完成身份识别。
 *
 * 与 SecurityContext 的关系：
 *   SecurityContextHolder 是 Spring Security 保存“当前请求用户身份”的容器。
 *   认证成功后，框架后续的权限判断全部基于这里保存的 Authentication 对象；
 *   若容器为空，则所有需要认证的接口都会被判定为未认证并返回 401。
 *
 * 无状态设计：
 *   本项目不使用 HttpSession 保存登录状态，每个请求都独立完成一次令牌解析与身份还原，
 *   因此服务端的多个节点无需共享会话数据，可直接水平扩展。
 *
 * @author fast
 * @since 1.0
 */
@Component
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter {

    /**
     * 令牌服务
     *
     * 提供令牌的解析与校验能力：
     *   getLoginUserFromHeader(request) 从请求头取出令牌并还原出登录用户
     *   verifyToken(loginUser)          二次确认令牌是否已过期
     */
    @Resource
    private TokenService tokenService;


    /**
     * 过滤器核心逻辑：解析令牌并建立认证上下文
     *
     * 处理流程：
     *   1. 从请求头取出令牌并还原出登录用户
     *   2. 若已存在认证信息则跳过，避免重复认证覆盖已有的登录态
     *   3. 校验令牌有效期，并构造认证对象放入 SecurityContext
     *   4. 无论认证成功与否，最后都继续放行请求，由后续的权限规则决定放行还是拒绝
     *
     * 设计要点：
     *   第 4 步的放行是必须的。过滤器本身不决定“允许还是拒绝”，
     *   它只负责尽可能地识别身份；真正的拒绝动作由 SecurityConfig 中的规则完成。
     *   若这里直接返回而不调用 filterChain.doFilter，请求会永远停留在过滤器里，
     *   表现为前端一直转圈直到超时。
     *
     * @param request     当前请求对象
     * @param response    当前响应对象
     * @param filterChain 过滤器链，用于把请求继续交给下一个环节处理
     * @throws ServletException Servlet 层处理异常时抛出
     * @throws IOException      读写请求或响应流失败时抛出
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        //1.从请求头取出令牌并还原出登录用户
        //令牌缺失、被篡改、签名不匹配或已过期时, 该方法统一返回 null
        LoginUser loginUser = tokenService.getLoginUserFromHeader(request);

        //2.双重判断: 登录用户存在, 且当前上下文中还没有认证信息
        //后半个条件是为了避免覆盖已有的登录态(例如过滤器被重复注册时)
        if (Objects.nonNull(loginUser) && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                //3.1.二次确认令牌有效期, 已过期时抛出异常并进入 catch 分支
                tokenService.verifyToken(loginUser);

                //3.2.构造认证对象: 三个参数分别是 主体(登录用户) / 凭证(设为 null, 因为令牌已在前面校验过) / 权限列表
                //设为已认证状态, 后续的权限判断会直接读取这个对象
                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());

                //3.3.附加请求详情: 记录来源 IP、会话 ID 等, 便于日志与审计追溯
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                //3.4.把认证对象存入上下文, 后续的权限校验与业务代码即可读取到当前登录人
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            } catch (Exception e) {
                //4.认证过程出错(令牌过期等): 清空上下文, 保证请求以未认证身份继续流转
                //最终由权限规则判定是否放行, 未放行时返回 401
                SecurityContextHolder.clearContext();
            }
        }

        //5.放行请求: 继续执行过滤器链的下一个环节
        //无论前面认证成功与否, 都要走到这里把请求交出去
        filterChain.doFilter(request, response);
    }
}