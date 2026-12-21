package com.greenloop.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({"/u", "/u/**", "/r", "/r/**", "/admin", "/admin/**"})
    public String forward() {
        return "forward:/index.html";
    }
}
