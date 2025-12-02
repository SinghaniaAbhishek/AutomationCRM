package com.crm.security;

import com.crm.entity.Member;
import com.crm.entity.Role;
import com.crm.entity.RolePermission;
import com.crm.repository.MemberRepository;
import com.crm.repository.RolePermissionRepository;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Aspect
@Component
public class PermissionAspect {

    private final MemberRepository memberRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public PermissionAspect(MemberRepository memberRepository,
                            RolePermissionRepository rolePermissionRepository) {
        this.memberRepository = memberRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Before("@within(com.crm.security.PermissionCheck) || @annotation(com.crm.security.PermissionCheck)")
    public void checkPermission(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        PermissionCheck annotation = method.getAnnotation(PermissionCheck.class);
        if (annotation == null) {
            annotation = method.getDeclaringClass().getAnnotation(PermissionCheck.class);
        }
        if (annotation == null) {
            return; // nothing to enforce
        }

        String requiredPermission = annotation.value();
        if (requiredPermission == null || requiredPermission.isBlank()) {
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Not authenticated");
        }

        String email = auth.getName();
        Member member = memberRepository.findByEmailWithRoleAndOrganization(email)
                .orElseThrow(() -> new AccessDeniedException("User not found"));

        Role role = member.getRole();
        if (role == null) {
            throw new AccessDeniedException("No role assigned");
        }

        // Admin bypass: Admins implicitly have all permissions
        if ("Admin".equalsIgnoreCase(role.getRoleName())) {
            return;
        }

        List<RolePermission> mappings = rolePermissionRepository.findByRole(role);
        List<String> permissions = mappings.stream()
                .map(rp -> rp.getPermission().getPermissionName())
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (!permissions.contains(requiredPermission)) {
            throw new AccessDeniedException("Missing required permission: " + requiredPermission);
        }
    }
}
