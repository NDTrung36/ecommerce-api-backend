package com.ndt.ecommerce.role.repository;

import com.ndt.ecommerce.role.entity.Role;
import com.ndt.ecommerce.role.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);
}
