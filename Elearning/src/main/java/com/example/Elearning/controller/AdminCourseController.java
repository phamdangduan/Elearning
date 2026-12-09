package com.example.Elearning.controller;

import com.example.Elearning.dto.ApiResponse;
import com.example.Elearning.dto.response.CourseResponse;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.enums.PaymentStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.exception.SuccessCode;
import com.example.Elearning.repository.CourseRepository;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.LessonProgressRepository;
import com.example.Elearning.repository.PaymentRequestRepository;
import com.example.Elearning.mapper.CourseMapper;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/admin/courses")
public class AdminCourseController {
    CourseRepository courseRepository;
    EnrollmentRepository enrollmentRepository;
    LessonProgressRepository lessonProgressRepository;
    PaymentRequestRepository paymentRequestRepository;
    CourseMapper courseMapper;

    @PutMapping("/{id}/approve")
    @CacheEvict(value = "courses", key = "#id")
    public ApiResponse<CourseResponse> approveCourse(@PathVariable String id) {
        var course = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        course.setStatus(CourseStatus.PUBLISHED);
        course.setUpdatedAt(java.time.LocalDateTime.now());
        var saved = courseRepository.save(course);
        return ApiResponse.ok(courseMapper.toResponse(saved), SuccessCode.UPDATED_COURSE);
    }

    @PutMapping("/{id}/reject")
    @CacheEvict(value = "courses", key = "#id")
    public ApiResponse<CourseResponse> rejectCourse(@PathVariable String id, @RequestBody Map<String, String> body) {
        var course = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        course.setStatus(CourseStatus.ARCHIVED); // Rejecting moves status to ARCHIVED
        course.setUpdatedAt(java.time.LocalDateTime.now());
        var saved = courseRepository.save(course);
        return ApiResponse.ok(courseMapper.toResponse(saved), SuccessCode.UPDATED_COURSE);
    }

    @PatchMapping("/{id}")
    @CacheEvict(value = "courses", key = "#id")
    public ApiResponse<CourseResponse> patchCourse(@PathVariable String id, @RequestBody Map<String, Object> body) {
        var course = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        if (body != null && body.containsKey("status")) {
            Object raw = body.get("status");
            if (!(raw instanceof String statusStr) || statusStr.isBlank()) {
                throw new AppException(ErrorCode.INVALID_PARAMETER);
            }
            try {
                course.setStatus(CourseStatus.valueOf(statusStr.trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new AppException(ErrorCode.INVALID_PARAMETER);
            }
        }
        course.setUpdatedAt(java.time.LocalDateTime.now());
        var saved = courseRepository.save(course);
        return ApiResponse.ok(courseMapper.toResponse(saved), SuccessCode.UPDATED_COURSE);
    }

    @DeleteMapping("/{id}")
    @Transactional
    @CacheEvict(value = "courses", key = "#id")
    public ApiResponse<Void> deleteCourse(@PathVariable String id) {
        var course = courseRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        boolean hasConfirmedPayments = paymentRequestRepository.existsByCourseIdAndStatus(id, PaymentStatus.CONFIRMED);
        Integer enrolledCount = enrollmentRepository.countByCourse_Id(id);
        boolean hasEnrollments = enrolledCount != null && enrolledCount > 0;

        // Khóa học đã có học viên hoặc giao dịch thành công → chuyển sang ARCHIVED để giữ toàn vẹn sổ cái doanh thu & tránh lỗi FK
        if (hasConfirmedPayments || hasEnrollments) {
            course.setStatus(CourseStatus.ARCHIVED);
            course.setUpdatedAt(java.time.LocalDateTime.now());
            courseRepository.save(course);
            return ApiResponse.ok(null, SuccessCode.DELETED_COURSE);
        }

        lessonProgressRepository.deleteByCourseId(id);
        paymentRequestRepository.deleteByCourseId(id);
        courseRepository.delete(course);

        return ApiResponse.ok(null, SuccessCode.DELETED_COURSE);
    }
}
