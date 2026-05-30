package com.ximalaya.waybill.controller;

import com.ximalaya.waybill.dto.WaybillForm;
import com.ximalaya.waybill.service.WaybillService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/waybills")
public class AdminWaybillController {

    private final WaybillService waybillService;

    public AdminWaybillController(WaybillService waybillService) {
        this.waybillService = waybillService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("waybills", waybillService.findAll());
        return "admin/waybill-list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new WaybillForm());
        model.addAttribute("isEdit", false);
        return "admin/waybill-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        return waybillService.findById(id)
                .map(waybill -> {
                    model.addAttribute("form", waybillService.toForm(waybill));
                    model.addAttribute("isEdit", true);
                    return "admin/waybill-form";
                })
                .orElse("redirect:/admin/waybills");
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("form") WaybillForm form,
                       BindingResult bindingResult,
                       Model model,
                       RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/waybill-form";
        }
        try {
            waybillService.save(form);
            redirectAttributes.addFlashAttribute("successMsg", "保存成功");
            return "redirect:/admin/waybills";
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMsg", e.getMessage());
            model.addAttribute("isEdit", form.getId() != null);
            return "admin/waybill-form";
        }
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        waybillService.delete(id);
        redirectAttributes.addFlashAttribute("successMsg", "已删除");
        return "redirect:/admin/waybills";
    }
}
