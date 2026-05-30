package com.ximalaya.waybill.controller;

import com.ximalaya.waybill.entity.Waybill;
import com.ximalaya.waybill.service.WaybillService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PublicController {

    private final WaybillService waybillService;

    public PublicController(WaybillService waybillService) {
        this.waybillService = waybillService;
    }

    @GetMapping({"/", "/track"})
    public String track(@RequestParam(required = false) String no, Model model) {
        if (no != null && !no.isBlank()) {
            waybillService.findByTrackingNo(no).ifPresentOrElse(
                    waybill -> {
                        model.addAttribute("waybill", waybill);
                        model.addAttribute("found", true);
                    },
                    () -> {
                        model.addAttribute("found", false);
                        model.addAttribute("errorMsg", "未找到运单号：" + no.trim());
                    }
            );
            model.addAttribute("trackingNo", no.trim());
        }
        return "track";
    }
}
