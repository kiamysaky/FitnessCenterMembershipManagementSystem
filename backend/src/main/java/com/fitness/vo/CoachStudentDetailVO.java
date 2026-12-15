package com.fitness.vo;

import java.util.List;

/** 学员档案、全部持卡与当前教练的授课记录。 */
public record CoachStudentDetailVO(MemberVO member, List<MemberCardVO> cards, List<PrivateTrainingVO> privateLessons,
                                  List<CourseBookingVO> groupBookings) {
}
