package com.xishi.helper;

import com.xishi.helper.entity.Member;

public final class TestMemberFactory {

    private TestMemberFactory() {
    }

    public static Member member(Long id, String username, String role, String name) {
        Member member = new Member();
        member.setId(id);
        member.setUsername(username);
        member.setRole(role);
        member.setName(name);
        member.setPassword("$2a$10$test-only-password-hash");
        member.setTokenVersion(1);
        return member;
    }
}
