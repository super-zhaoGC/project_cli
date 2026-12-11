package com.fast.system.controller;

import com.fast.system.model.AjaxResult;
import com.fast.system.model.entity.User;
import com.fast.system.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/")
public class IndexController extends BaseController {

    @Resource
    private UserService userService;

    @GetMapping
    public String home() {
        return "你好";
    }

    @GetMapping("/selectByUserName/{userName}")
    public AjaxResult selectByUserName(@PathVariable String userName) {
        User user = userService.selectByUserName(userName);
        if (user == null) {
            return error("用户不存在");
        }
        return success(user);
    }
}
