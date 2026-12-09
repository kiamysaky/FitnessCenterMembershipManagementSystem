package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.MemberCard;
import org.apache.ibatis.annotations.Select;

public interface MemberCardMapper extends BaseMapper<MemberCard> {
    @Select("SELECT COALESCE((SELECT seq FROM sqlite_sequence WHERE name = 'member_card'), 0) + 1")
    long nextCardSequence();

}
