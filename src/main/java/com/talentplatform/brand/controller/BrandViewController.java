package com.talentplatform.brand.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BrandViewController {

    @GetMapping({"/brand/onboarding", "/brand/dashboard"})
    public String brandSpaRoutes() {
        return "forward:/dashboards/brands.html";
    }
}
