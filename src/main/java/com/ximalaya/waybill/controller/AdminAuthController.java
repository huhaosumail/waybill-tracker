package com.ximalaya.waybill.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin")
public class AdminAuthController {

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if ("captcha".equals(error)) {
            model.addAttribute("errorMsg", "验证码错误或已过期");
        } else if (error != null) {
            model.addAttribute("errorMsg", "用户名或密码错误");
        }
        if (logout != null) {
            model.addAttribute("successMsg", "已安全退出");
        }
        return "admin/login";
    }
}
