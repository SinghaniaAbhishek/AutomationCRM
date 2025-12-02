package com.crm.service;

import com.crm.entity.Member;
import com.crm.entity.Permission;
import com.crm.entity.Role;
import com.crm.entity.RolePermission;
import com.crm.repository.MemberRepository;
import com.crm.repository.PermissionRepository;
import com.crm.repository.RolePermissionRepository;
import com.crm.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RbacService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final MemberRepository memberRepository;

    private static final List<DefaultPermission> DEFAULT_PERMISSIONS = List.of(
            new DefaultPermission("CREATE_LEAD", "Create leads"),
            new DefaultPermission("UPDATE_LEAD", "Update leads"),
            new DefaultPermission("DELETE_CONTACT", "Delete contacts"),
            new DefaultPermission("VIEW_DASHBOARD", "View main dashboard"),
            new DefaultPermission("MANAGE_WORKFLOW", "Manage automation workflows"),
            new DefaultPermission("ASSIGN_TICKET", "Assign and manage support tickets"),
            new DefaultPermission("VIEW_ANALYTICS", "View analytics and reports"),
            new DefaultPermission("MANAGE_ROLES", "Administer roles and permissions")
    );

    public RbacService(RoleRepository roleRepository,
                       PermissionRepository permissionRepository,
                       RolePermissionRepository rolePermissionRepository,
                       MemberRepository memberRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.memberRepository = memberRepository;
    }

    /** Ensure default permissions exist whenever RBAC data is queried. */
    @Transactional
    public List<Permission> getAllPermissionsEnsuringDefaults() {
        for (DefaultPermission dp : DEFAULT_PERMISSIONS) {
            permissionRepository.findByPermissionName(dp.name)
                    .orElseGet(() -> {
                        Permission p = new Permission();
                        p.setPermissionName(dp.name);
                        p.setDescription(dp.description);
                        return permissionRepository.save(p);
                    });
        }
        return permissionRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<RoleWithPermissionsDto> getAllRolesWithPermissions() {
        List<Role> roles = roleRepository.findAll();
        Map<Long, List<String>> permsByRole = new HashMap<>();

        for (Role role : roles) {
            List<RolePermission> rps = rolePermissionRepository.findByRole(role);
            List<String> permNames = rps.stream()
                    .map(rp -> rp.getPermission().getPermissionName())
                    .sorted()
                    .collect(Collectors.toList());
            permsByRole.put(role.getRoleId(), permNames);
        }

        return roles.stream().map(r -> {
            RoleWithPermissionsDto dto = new RoleWithPermissionsDto();
            dto.id = r.getRoleId();
            dto.name = r.getRoleName();
            dto.permissions = permsByRole.getOrDefault(r.getRoleId(), Collections.emptyList());
            return dto;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void assignPermissionsToRole(Long roleId, List<String> permissionNames) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));
        if (permissionNames == null || permissionNames.isEmpty()) {
            return;
        }
        for (String name : permissionNames) {
            if (name == null || name.isBlank()) continue;
            Permission permission = permissionRepository.findByPermissionName(name)
                    .orElseGet(() -> {
                        Permission p = new Permission();
                        p.setPermissionName(name);
                        p.setDescription(name);
                        return permissionRepository.save(p);
                    });
            rolePermissionRepository.findByRoleAndPermission(role, permission)
                    .orElseGet(() -> {
                        RolePermission rp = new RolePermission();
                        rp.setRole(role);
                        rp.setPermission(permission);
                        return rolePermissionRepository.save(rp);
                    });
        }
    }

    @Transactional
    public void revokePermissionFromRole(Long roleId, Long permissionId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new RuntimeException("Role not found"));
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new RuntimeException("Permission not found"));
        rolePermissionRepository.deleteByRoleAndPermission(role, permission);
    }

    @Transactional(readOnly = true)
    public UserRbacInfoDto getUserRbacInfo(Long memberId) {
        Member member = memberRepository.findByIdWithRelations(memberId);
        if (member == null) {
            throw new RuntimeException("Member not found");
        }
        UserRbacInfoDto dto = new UserRbacInfoDto();
        dto.memberId = member.getMemberId();
        dto.name = member.getName();
        dto.email = member.getEmail();

        Role role = member.getRole();
        if (role != null) {
            dto.roles = List.of(role.getRoleName());
            List<RolePermission> rps = rolePermissionRepository.findByRole(role);
            dto.permissions = rps.stream()
                    .map(rp -> rp.getPermission().getPermissionName())
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            dto.roles = List.of();
            dto.permissions = List.of();
        }
        return dto;
    }

    @Transactional
    public void assignRolesToUser(Long memberId, List<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            return;
        }
        String roleName = roleNames.get(0);
        Member member = memberRepository.findByIdWithRelations(memberId);
        if (member == null) {
            throw new RuntimeException("Member not found");
        }
        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
        member.setRole(role);
        memberRepository.save(member);
    }

    @Transactional
    public void revokeRoleFromUser(Long memberId, Long roleId) {
        Member member = memberRepository.findByIdWithRelations(memberId);
        if (member == null) {
            throw new RuntimeException("Member not found");
        }
        Role current = member.getRole();
        if (current == null || !Objects.equals(current.getRoleId(), roleId)) {
            return; // nothing to do
        }
        // Fallback to a safe basic role if available, otherwise keep as is.
        Optional<Role> userRole = roleRepository.findByRoleName("User");
        if (userRole.isPresent()) {
            member.setRole(userRole.get());
            memberRepository.save(member);
        } else {
            throw new RuntimeException("Cannot revoke the only role from user; base 'User' role not found");
        }
    }

    public static class RoleWithPermissionsDto {
        public Long id;
        public String name;
        public List<String> permissions;
    }

    public static class UserRbacInfoDto {
        public Long memberId;
        public String name;
        public String email;
        public List<String> roles;
        public List<String> permissions;
    }

    private record DefaultPermission(String name, String description) {}
}
