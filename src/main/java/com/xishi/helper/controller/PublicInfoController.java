package com.xishi.helper.controller;

import com.xishi.helper.dto.CoupleInfoResponse;
import com.xishi.helper.repository.MemberRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicInfoController {

    private final MemberRepository memberRepository;

    public PublicInfoController(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @GetMapping("/couple")
    public CoupleInfoResponse couple() {
        String groomName = memberRepository.findFirstByRoleOrderByIdAsc("GROOM")
                .map(member -> maskName(member.getName(), "新郎"))
                .orElse("新郎");
        String brideName = memberRepository.findFirstByRoleOrderByIdAsc("BRIDE")
                .map(member -> maskName(member.getName(), "新娘"))
                .orElse("新娘");
        return new CoupleInfoResponse(
                groomName,
                brideName,
                memberRepository.countByRole("GROOM"),
                memberRepository.countByRole("BRIDE"));
    }

    private String maskName(String name, String fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String normalized = name.trim();
        if (fallback.equals(normalized)) {
            return normalized;
        }
        if (normalized.length() == 1) {
            return "*";
        }
        if (normalized.length() == 2) {
            return normalized.charAt(0) + "*";
        }
        return normalized.charAt(0) + "*" + normalized.charAt(normalized.length() - 1);
    }
}
