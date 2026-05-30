package com.ximalaya.waybill.controller;

import com.ximalaya.waybill.service.CaptchaService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/captcha")
public class CaptchaController {

    private final CaptchaService captchaService;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> captcha() {
        CaptchaService.CaptchaResult result = captchaService.generate();
        return Map.of(
                "token", result.token(),
                "image", "data:image/png;base64," + result.imageBase64()
        );
    }
}
