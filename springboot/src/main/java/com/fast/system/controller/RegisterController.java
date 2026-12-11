package com.fast.system.controller;

import com.fast.system.constants.RoleIdConstants;
import com.fast.system.model.AjaxResult;
import com.fast.system.model.entity.User;
import com.fast.system.model.dto.user.UserRegister;
import com.fast.system.service.UserService;
import com.fast.system.utils.PasswordUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegisterController extends BaseController {

    @Resource
    private UserService userService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody UserRegister userRegister) {
        String userName = userRegister.getUserName();
        String password = userRegister.getPassword();
        if (userName == null || userName.isEmpty()) {
            return error("用户名不能为空");
        }
        if (password == null || password.isEmpty()) {
            return error("密码不能为空");
        }

        User newUser = new User();
        newUser.setUserName(userName);
        newUser.setRoleId(RoleIdConstants.USER_ROLE_ID);
        // 密码加密后再入库，数据库里不保存明文
        newUser.setPassword(PasswordUtils.encryptPassword(password));
        boolean result = userService.registerUser(newUser);
        if (!result) {
            return error("注册失败");
        }
        return success("注册成功");
    }
}
