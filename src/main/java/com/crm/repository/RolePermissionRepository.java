package com.crm.repository;

import com.crm.entity.Role;
import com.crm.entity.RolePermission;
import com.crm.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    List<RolePermission> findByRole(Role role);

    List<RolePermission> findByPermission(Permission permission);

    Optional<RolePermission> findByRoleAndPermission(Role role, Permission permission);

    void deleteByRoleAndPermission(Role role, Permission permission);
}
