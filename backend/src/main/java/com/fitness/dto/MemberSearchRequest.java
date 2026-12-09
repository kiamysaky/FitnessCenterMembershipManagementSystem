package com.fitness.dto;

import com.fitness.common.enums.MemberStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** 分页检索条件，可组合使用。 */
public class MemberSearchRequest {
    @Size(max = 50, message = "关键字不能超过 50 个字符")
    private String keyword;
    @Size(max = 50, message = "姓名不能超过 50 个字符")
    private String realName;
    @Size(max = 11, message = "手机号不能超过 11 位")
    private String phone;
    @Size(max = 40, message = "会员编号不能超过 40 个字符")
    private String memberNo;
    private MemberStatus status;
    @Min(value = 1, message = "页码必须大于 0")
    private int pageNum = 1;
    @Min(value = 1, message = "每页条数必须大于 0")
    @Max(value = 100, message = "每页最多查询 100 条")
    private int pageSize = 10;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getMemberNo() {
        return memberNo;
    }

    public void setMemberNo(String memberNo) {
        this.memberNo = memberNo;
    }

    public MemberStatus getStatus() {
        return status;
    }

    public void setStatus(MemberStatus status) {
        this.status = status;
    }

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}
