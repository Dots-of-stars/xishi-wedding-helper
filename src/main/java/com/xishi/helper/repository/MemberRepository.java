package com.xishi.helper.repository;

import com.xishi.helper.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByName(String name);

    Optional<Member> findByPhone(String phone);

    boolean existsByPhone(String phone);

    long countByRole(String role);

    Optional<Member> findFirstByRoleOrderByIdAsc(String role);
}
