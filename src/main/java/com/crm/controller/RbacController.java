package com.crm.controller;

import com.crm.service.RbacService;
import com.crm.service.RbacService.RoleWithPermissionsDto;
import com.crm.service.RbacService.UserRbacInfoDto;
import com.crm.entity.Permission;
import com.crm.util.AuthenticationUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/rbac")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('Admin','Manager')")
public class RbacController {

    private final RbacService rbacService;
    private final AuthenticationUtils authenticationUtils;

    public RbacController(RbacService rbacService,
                          AuthenticationUtils authenticationUtils) {
        this.rbacService = rbacService;
        this.authenticationUtils = authenticationUtils;
    }

    @GetMapping("/permissions")
    public ResponseEntity<?> getPermissions(Authentication authentication, HttpServletRequest request) {
        // orgId resolved for multi-tenant context even though permissions are global for now
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<Permission> list = rbacService.getAllPermissionsEnsuringDefaults();
        List<PermissionDto> dtos = list.stream().map(PermissionDto::fromEntity).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/roles")
    public ResponseEntity<?> getRoles(Authentication authentication, HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<RoleWithPermissionsDto> roles = rbacService.getAllRolesWithPermissions();
        return ResponseEntity.ok(roles);
    }

    @PostMapping("/roles/{roleId}/permissions")
    public ResponseEntity<?> assignPermissions(@PathVariable("roleId") Long roleId,
                                               @RequestBody Map<String, List<String>> body,
                                               Authentication authentication,
                                               HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<String> permissionNames = body.getOrDefault("permissionNames", List.of());
        rbacService.assignPermissionsToRole(roleId, permissionNames);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/roles/{roleId}/permissions/{permissionId}")
    public ResponseEntity<?> revokePermission(@PathVariable("roleId") Long roleId,
                                              @PathVariable("permissionId") Long permissionId,
                                              Authentication authentication,
                                              HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        rbacService.revokePermissionFromRole(roleId, permissionId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/users/{memberId}")
    public ResponseEntity<?> getUserInfo(@PathVariable("memberId") Long memberId,
                                         Authentication authentication,
                                         HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        UserRbacInfoDto dto = rbacService.getUserRbacInfo(memberId);
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/users/{memberId}/roles")
    public ResponseEntity<?> assignRolesToUser(@PathVariable("memberId") Long memberId,
                                               @RequestBody Map<String, List<String>> body,
                                               Authentication authentication,
                                               HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        List<String> roleNames = body.getOrDefault("roleNames", List.of());
        rbacService.assignRolesToUser(memberId, roleNames);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/users/{memberId}/roles/{roleId}")
    public ResponseEntity<?> revokeRoleFromUser(@PathVariable("memberId") Long memberId,
                                                @PathVariable("roleId") Long roleId,
                                                Authentication authentication,
                                                HttpServletRequest request) {
        authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        rbacService.revokeRoleFromUser(memberId, roleId);
        return ResponseEntity.ok().build();
    }

    public static class PermissionDto {
        public Long id;
        public String permissionName;
        public String description;

        public static PermissionDto fromEntity(Permission p) {
            PermissionDto dto = new PermissionDto();
            dto.id = p.getPermissionId();
            dto.permissionName = p.getPermissionName();
            dto.description = p.getDescription();
            return dto;
        }
    }
}
