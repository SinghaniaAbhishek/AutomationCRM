package com.crm.controller;

import com.crm.service.ForecastService;
import com.crm.service.ForecastService.ForecastDto;
import com.crm.security.PermissionCheck;
import com.crm.util.AuthenticationUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/forecast")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('Admin','Manager','Sales Rep')")
@PermissionCheck("VIEW_ANALYTICS")
public class ForecastController {

    private final ForecastService forecastService;
    private final AuthenticationUtils authenticationUtils;

    public ForecastController(ForecastService forecastService,
                              AuthenticationUtils authenticationUtils) {
        this.forecastService = forecastService;
        this.authenticationUtils = authenticationUtils;
    }

    @GetMapping
    public ResponseEntity<?> getForecast(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        ForecastDto dto = forecastService.getForecast(orgId);
        return ResponseEntity.ok(dto);
    }
}