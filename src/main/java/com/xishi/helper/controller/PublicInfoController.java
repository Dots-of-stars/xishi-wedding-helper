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
                .map(member -> member.getName())
                .orElse("新郎");
        String brideName = memberRepository.findFirstByRoleOrderByIdAsc("BRIDE")
                .map(member -> member.getName())
                .orElse("新娘");
        return new CoupleInfoResponse(
                groomName,
                brideName,
                memberRepository.countByRole("GROOM"),
                memberRepository.countByRole("BRIDE"));
    }
}
