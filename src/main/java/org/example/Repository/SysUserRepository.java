package org.example.Repository;

import org.example.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SysUserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    User findByusername(String username);

    boolean existsByUserNo(String userNo);
}
