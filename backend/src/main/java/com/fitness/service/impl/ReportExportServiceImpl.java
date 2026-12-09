package com.fitness.service.impl;

import com.fitness.common.api.PageResult;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.entity.FinanceTransaction;
import com.fitness.mapper.FinanceTransactionMapper;
import com.fitness.service.MemberService;
import com.fitness.service.ReportExportService;
import com.fitness.vo.DownloadVO;
import com.fitness.vo.MemberVO;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 生成可在 Excel 打开的 UTF-8 BOM 台账。 */
@Service
public class ReportExportServiceImpl implements ReportExportService {
    private static final int BATCH_SIZE = 100;

    private final FinanceTransactionMapper transactions;
    private final FinanceLedger ledger;
    private final MemberService memberService;

    public ReportExportServiceImpl(FinanceTransactionMapper transactions, FinanceLedger ledger, MemberService memberService) {
        this.transactions = transactions;
        this.ledger = ledger;
        this.memberService = memberService;
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadVO transactions(TransactionSearchRequest filter) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        appendRow(csv, "流水号", "会员ID", "会员卡ID", "类型", "金额", "支付方式", "状态", "关联原单ID", "项目说明", "操作人ID", "时间");
        for (FinanceTransaction row : transactions.selectList(ledger.matching(filter, filter.getMemberId()))) {
            appendRow(csv, row.getTxNo(), row.getMemberId(), row.getCardId(), row.getTxType(),
                    row.getAmount().setScale(2).toPlainString(), row.getPaymentMethod(), row.getStatus(),
                    row.getRefTxId(), row.getItemDesc(), row.getOperatorId(), row.getCreatedAt());
        }
        return download("transactions.csv", csv);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadVO members(MemberSearchRequest filter, LoginUser operator) {
        StringBuilder csv = new StringBuilder("\uFEFF");
        appendRow(csv, "会员编号", "姓名", "手机号", "性别", "会员等级", "积分", "状态", "建档时间");
        filter.setPageSize(BATCH_SIZE);
        int page = 1;
        PageResult<MemberVO> result;
        do {
            filter.setPageNum(page++);
            result = memberService.search(filter, operator);
            for (MemberVO row : result.getRecords()) {
                appendRow(csv, row.getMemberNo(), row.getRealName(), row.getPhone(), row.getGender(),
                        row.getLevelName(), row.getPoints(), row.getStatus(), row.getCreatedAt());
            }
        } while ((page - 1L) * BATCH_SIZE < result.getTotal());
        return download("members.csv", csv);
    }

    /** 双引号、逗号和换行遵循 CSV 转义规则，并防止 Excel 执行用户输入的公式。 */
    private void appendRow(StringBuilder csv, Object... fields) {
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) {
                csv.append(',');
            }
            Object field = fields[index];
            if (field != null) {
                String value = field.toString();
                String trimmed = value.stripLeading();
                if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
                    value = "'" + value;
                }
                csv.append('"').append(value.replace("\"", "\"\"")).append('"');
            }
        }
        csv.append("\r\n");
    }

    private DownloadVO download(String name, StringBuilder csv) {
        return new DownloadVO(name, csv.toString().getBytes(StandardCharsets.UTF_8));
    }
}
