package com.fast.system.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/*
 * fast框架自定义配置类
 * 绑定 application.yml 中 fast 前缀下的配置项
 * */
@Component
@ConfigurationProperties(prefix = "fast")
public class fastConfig {
    /**
     * 文件上传路径，对应配置文件 fast.profile
     * <p>
     * 这里使用静态变量，是为了方便在非 Spring 管理的类（如工具类、静态方法）中
     * 直接通过 fastConfig.getProfile() 获取配置值，无需到处注入 Bean
     */
    private static String profile;

    /**
     * 获取文件上传路径
     *
     * @return 文件上传路径，如 ./file
     */
    public static String getProfile() {
        return profile;
    }

    /**
     * 设置文件上传路径
     * <p>
     * 该方法由 Spring 在容器启动、绑定配置属性时自动调用，
     * 通过静态字段赋值，使配置值对整个应用全局可见
     *
     * @param profile 文件上传路径
     */
    public void setProfile(String profile) {
        fastConfig.profile = profile;
    }
}