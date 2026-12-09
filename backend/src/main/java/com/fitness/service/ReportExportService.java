package com.fitness.service;

import com.fitness.config.security.LoginUser;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.vo.DownloadVO;

public interface ReportExportService {
    /** 按筛选条件导出所有匹配的流水或会员台账。 */
    DownloadVO transactions(TransactionSearchRequest filter);

    DownloadVO members(MemberSearchRequest filter, LoginUser operator);
}
