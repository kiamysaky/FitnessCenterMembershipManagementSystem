package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.CourseStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.CourseRequest;
import com.fitness.service.CourseService;
import com.fitness.vo.CourseVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 团课课程库接口。 */
@RestController
@RequestMapping("/api/v1/courses")
@SecurityRequirement(name = "bearerAuth")
public class CourseController {
    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    /** 按分类和状态查询团课。 */
    @GetMapping
    public Result<List<CourseVO>> list(@RequestParam(required = false) String category,
            @RequestParam(required = false) CourseStatus status,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.listCourses(category, status, operator));
    }

    /** 新建团课课程。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<CourseVO> create(@Valid @RequestBody CourseRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.createCourse(request, operator));
    }

    /** 编辑团课课程。 */
    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<CourseVO> update(@PathVariable @Positive long id, @Valid @RequestBody CourseRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.updateCourse(id, request, operator));
    }

    /** 删除团课课程或下线已有历史排课的课程。 */
    @DeleteMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<Void> delete(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.deleteCourse(id, operator);
        return Result.ok(null);
    }
}
