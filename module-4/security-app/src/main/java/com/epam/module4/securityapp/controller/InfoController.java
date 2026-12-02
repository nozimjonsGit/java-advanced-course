package com.epam.module4.securityapp.controller;

import com.epam.module4.securityapp.dto.InfoResponse;
import com.epam.module4.securityapp.service.InfoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InfoController {

    private final InfoService infoService;

    public InfoController(InfoService infoService) {
        this.infoService = infoService;
    }

    @GetMapping("/info")
    public InfoResponse info() {
        return infoService.info();
    }
}
