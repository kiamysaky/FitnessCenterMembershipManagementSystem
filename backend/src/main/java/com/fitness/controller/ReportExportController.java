package com.fitness.controller;

import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.service.ReportExportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 财务流水及会员台账 CSV 下载。 */
@RestController
@RequestMapping("/api/v1/exports")
@SecurityRequirement(name = "bearerAuth")
@RequireRoles({Role.ADMIN, Role.STAFF})
public class ReportExportController {
    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");
    private final ReportExportService service;

    public ReportExportController(ReportExportService service) {
        this.service = service;
    }

    /** 按筛选条件导出财务流水。 */
    @GetMapping("/transactions.csv")
    public ResponseEntity<byte[]> transactions(@Valid @ModelAttribute TransactionSearchRequest filter) {
        return Attachments.download(service.transactions(filter), CSV);
    }

    /** 按筛选条件导出会员台账。 */
    @GetMapping("/members.csv")
    public ResponseEntity<byte[]> members(@Valid @ModelAttribute MemberSearchRequest filter,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Attachments.download(service.members(filter, operator), CSV);
    }
}
