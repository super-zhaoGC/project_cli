package com.fast.system.config;


import com.fast.system.configure.JwtAuthenticationTokenFilter;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 安全配置类
 * <p>
 * 这个类负责告诉 Spring Security：请求进来时，你该用哪一套规则来把关
 * <p>
 * 本项目使用的是 JWT（无状态令牌）的认证方案，因此整体思路是：
 * 1. 不依赖服务器端存储的 Session，每次请求都靠请求头里的令牌自证身份
 * 2. 关闭 CSRF 校验（因为我们不是用 Cookie 传递凭证，改用 Authorization 头传令牌）
 * 3. 关闭页面框架限制，方便接口被嵌入到其他页面中
 * <p>
 * 认证链路的三个协作角色（都在本类中被串接起来）：
 * JwtAuthenticationTokenFilter —— 过滤器，负责识别身份
 * 从请求头取出 JWT 令牌并还原出登录用户，成功后放入 SecurityContext。
 * 它只负责“认出你是谁”，不负责“准不准你进”。
 * authorizeHttpRequests —— 授权规则，负责决定放行还是拒绝
 * permitAll 放行白名单接口，authenticated 要求其余接口必须已认证。
 * JwtAuthenticationEntryPoint —— 入口点，负责认证失败时怎么回应
 * 未认证的请求被拒绝时，由它统一返回 401 + JSON 结构，
 * 避免前端收到默认的 302 重定向到登录页。
 * <p>
 * 形象比喻：
 * 可以把这个类看做是系统的“安检门”配置中心：规则在这里定好，
 * 每一个请求都要先经过这里定义的过滤器链，才能进入真正的业务代码
 *
 * @author fast
 * @since 1.0
 */
@EnableMethodSecurity(securedEnabled = true) // 开启方法级权限注解: 允许在方法/接口上用 @Secured、@PreAuthorize 声明权限
@Configuration // 标识这是一个配置类: 告诉 Spring 启动时加载我
public class SecurityConfig {

    /**
     * 认证失败响应入口点
     * <p>
     * 类型声明为接口 AuthenticationEntryPoint，容器中对应的实现类是
     * JwtAuthenticationEntryPoint（它标注了 @Component，会被自动注册为 Bean）。
     * <p>
     * 作用：当请求因缺少令牌或令牌无效而无法通过认证时，Spring Security 会调用它，
     * 由它统一输出 HTTP 401 + AjaxResult 结构的 JSON，
     * 让前端能按统一结构解析并提示“登录已过期，请重新登录”。
     */
    @Resource
    private AuthenticationEntryPoint authenticationEntryPoint;

    /**
     * JWT 令牌认证过滤器
     * <p>
     * 作用：在请求进入业务代码之前完成身份识别，是整个认证链路的第一个环节。
     * <p>
     * 注意：该类同时标注了 @Component，会被 Spring Boot 自动注册进 Servlet 容器，
     * 而这里又通过 addFilterBefore 把它插进了 Spring Security 的过滤器链，
     * 因此它实际会被注册两次。由于它继承自 OncePerRequestFilter，
     * 框架会通过请求属性标记保证同一次请求中只真正执行一次，不会造成重复认证。
     */
    @Resource
    private JwtAuthenticationTokenFilter authenticationTokenFilter;

    /**
     * 构建 Spring Security 的过滤器链
     * <p>
     * 过滤器链就是一串按顺序执行的检查动作（相当于“进园区要过的几道关卡”）：
     * 跨域检查 -> CSRF 检查 -> 响应头检查 -> 会话管理
     * -> 异常处理 -> 授权规则 -> 退出登录 -> 自定义 JWT 过滤器
     * <p>
     * 注意：本方法需要标注 @Bean 才会被 Spring Security 收集并真正生效；
     * 否则 Spring Boot 会回退使用默认的安全配置（表单登录 + 生成的随机密码）
     *
     * @param http Spring Security 提供的安全构建器，用来逐项开启/关闭安全模块
     * @return 构建完成的过滤器链，会被放入 Spring 容器并在每次请求时执行
     * @throws Exception 构建过滤器链过程中出现异常时抛出
     */
    @Bean
    protected SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                //1.开启跨域支持: 使用默认策略, 自动复用容器中唯一的 CorsConfigurationSource Bean
                //也就是 ResourcesConfig#corsConfigurationSource 里配置好的那套跨域规则
                .cors(Customizer.withDefaults())
                //2.关闭 CSRF(跨站请求伪造)防护
                //CSRF 是针对"浏览器自动携带 Cookie"这种攻击的, 而我们用 Authorization 头传 JWT, 不受影响
                .csrf(AbstractHttpConfigurer::disable)
                //3.关闭 X-Frame-Options 响应头: 允许页面被 iframe 嵌套(比如后台管理页面、Swagger 页面)
                .headers(headers -> headers.frameOptions(frame -> frame.disable()))
                //4.设置为无状态会话: 服务端不创建 HttpSession 保存登录状态
                //每个请求都独立校验令牌, 天然支持水平扩展(多台服务器不需要共享 Session)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                //5.配置认证失败的响应方式: 由 authenticationEntryPoint 统一输出 401 + JSON
                //不配置的话会走 Spring Security 默认行为, 即 302 重定向到登录页(对前后端分离不友好)
                .exceptionHandling(e -> e.authenticationEntryPoint(authenticationEntryPoint))
                //6.配置授权规则: 声明哪些接口需要认证
                //permitAll 表示无需登录即可访问; anyRequest().authenticated() 表示其余接口一律要求已认证
                //注意: 这里的规则在 JwtAuthenticationTokenFilter 之后执行, 即"先认身份, 再看权限"
                .authorizeHttpRequests(req -> req
                        // /profile/** 是上传文件的静态资源映射（头像、附件等）：
                        // 浏览器用 <img src> 加载图片时不会带 Authorization 头，
                        // 如果这里要求认证，图片请求会被 401 拦截，前端表现为"上传成功但不回显"。
                        .requestMatchers("/login", "/register", "/profile/**").permitAll()
                        .anyRequest().authenticated()
                )
                //7.配置退出登录: 退出成功后跳回登录页
                //logoutSuccessHandler 指定了自定义处理器, 它会覆盖 logoutSuccessUrl 的跳转行为
                //这里只把响应状态置为 200, 由前端自行处理跳转逻辑
                //另外, 退出的默认入口是 POST /logout(且默认只接受 POST 请求)
                .logout(logout -> logout.logoutSuccessUrl("/login").logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_OK))
                )
                //8.把 JWT 认证过滤器插入到 UsernamePasswordAuthenticationFilter 之前
                //含义是: 在框架自带的表单登录过滤器之前先跑, 这样 JWT 解析出来的用户才能被后续的授权规则读到
                //addFilterBefore(过滤器, 参照过滤器) 表示插到参照过滤器的前面
                .addFilterBefore(authenticationTokenFilter, UsernamePasswordAuthenticationFilter.class);

        //构建并返回过滤器链, Spring Security 会把它装配进 FilterChainProxy
        return http.build();
    }
}