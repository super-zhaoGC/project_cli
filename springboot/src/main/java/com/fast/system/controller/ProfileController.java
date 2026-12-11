package com.fast.system.controller;

import com.fast.system.config.fastConfig;
import com.fast.system.model.AjaxResult;
import com.fast.system.model.LoginUser;
import com.fast.system.model.entity.User;
import com.fast.system.model.dto.user.UpdatePwd;
import com.fast.system.service.UserService;
import com.fast.system.utils.SecurityUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@RestController
@RequestMapping("/system/user")
public class ProfileController extends BaseController {

    @Resource
    private UserService userService;

    private final fastConfig fastConfig;

    public ProfileController(fastConfig fastConfig) {
        this.fastConfig = fastConfig;
    }

    @PostMapping("/profile/avatar")
    public AjaxResult avatar(@RequestParam MultipartFile file) throws IOException {
        if (!file.isEmpty()) {
            LoginUser loginUser = SecurityUtils.getLoginUser();

            String uploadDir = fastConfig.getProfile() + "/avatar";

            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String originalFilename = file.getOriginalFilename();

            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            } else {
                extension = "";
            }
            String uuid = UUID.randomUUID().toString().replaceAll("-", "");
            String uniqueFilename = uuid + extension;

            Path filePath = Paths.get(uploadDir, uniqueFilename);
            Files.write(filePath, file.getBytes());
            String avatar = "/profile/avatar/" + uniqueFilename;
            if (userService.updateAvatar(loginUser.getUserId(), avatar) > 0) {
                AjaxResult ajax = AjaxResult.success();
                ajax.put("avatar", avatar);
                loginUser.getUser().setAvatar(avatar);
                return ajax;
            }

        }
        return success();
    }

    @PutMapping("/profile")
    public AjaxResult updateProfile(@RequestBody User user) {
        String userName = user.getUserName();
        int sex = user.getSex();
        int result = userService.updateUserProfile(userName, sex);
        if (result > 0) {
            return success();
        } else {
            return error("更新失败");
        }
    }

    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody UpdatePwd updatePwd) {
        boolean result = userService.updatePwd(updatePwd);
        if (result) {
            return success("更新成功");
        } else {
            return error("更新失败");
        }
    }

}
