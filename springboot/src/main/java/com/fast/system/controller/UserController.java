package com.fast.system.controller;

import com.fast.system.model.AjaxResult;
import com.fast.system.model.common.TableDataInfo;
import com.fast.system.model.entity.User;
import com.fast.system.model.vo.UserVo;
import com.fast.system.service.UserService;
import com.fast.system.utils.PasswordUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/system/user")
public class UserController extends BaseController {
    @Resource
    private UserService userService;

    @GetMapping("/selectUserList")
    public TableDataInfo selectUserList(User user) {
        startPage();
        List<UserVo> userVoList = userService.selectUserList(user);
        return getDataTable(userVoList);
    }

    @PostMapping("/insert")
    public AjaxResult insertIser(@RequestBody User user) {

        return toAjax(userService.insertUser(user));
    }

    @GetMapping("/byUserId/{userId}")
    public AjaxResult selectUserByUserId(@PathVariable Long userId) {
        User user = userService.selectUserByUserId(userId);
        if (user == null) {
            return error("用户不存在");
        }
        return success(user);
    }

    @PutMapping("/update")
    public AjaxResult updateUser(@RequestBody User user) {

        return toAjax(userService.updateUser(user));
    }

    @DeleteMapping("/delete/{ids}")
    public AjaxResult deleteUser(@PathVariable Long[] ids) {
        if (ids == null || ids.length == 0) {
            return error("请选择用户");
        }
        int rows = userService.deleteBatchUser(ids);
        return toAjax(rows);
    }
}
