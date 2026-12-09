package com.example.Elearning.service.impl;

import com.example.Elearning.dto.response.CourseStatsDetailResponse;
import com.example.Elearning.dto.response.InstructorStatsResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.repository.CourseRepository;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.PaymentRequestRepository;
import com.example.Elearning.security.CurrentUser;
import com.example.Elearning.service.InstructorStatsService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class InstructorStatsServiceImpl implements InstructorStatsService {

    CourseRepository courseRepository;
    PaymentRequestRepository paymentRequestRepository;
    EnrollmentRepository enrollmentRepository;

    @Override
    public InstructorStatsResponse getInstructorStats(String instructorId) {
        log.info("Getting stats for instructor: {}", instructorId);
        boolean canViewPrivate = CurrentUser.isAdmin()
                || instructorId.equals(CurrentUser.getUserIdOrNull());

        // 1. Doanh thu chỉ trả cho chính giảng viên đó hoặc ADMIN (chặn lộ tài chính công khai)
        BigDecimal totalRevenue = canViewPrivate
                ? paymentRequestRepository.calculateTotalRevenueByInstructor(instructorId)
                : null;

        // 2. Đếm tổng số học sinh (unique)
        Long totalStudents = enrollmentRepository
                .countUniqueStudentsByInstructor(instructorId);

        // 3. Lấy danh sách khóa học (khách/người khác chỉ thấy khóa PUBLISHED)
        List<Course> allCourses = courseRepository.findAllByInstructorId(instructorId);
        List<Course> visibleCourses = canViewPrivate
                ? allCourses
                : allCourses.stream()
                        .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                        .collect(Collectors.toList());

        // 4. Đếm tổng số khóa học
        int totalCourses = canViewPrivate
                ? courseRepository.countCoursesByInstructor(instructorId).intValue()
                : visibleCourses.size();

        // 5. Tính rating trung bình của tất cả khóa học
        Double avgRating = courseRepository
                .calculateAverageRatingByInstructor(instructorId);
        BigDecimal averageRating = avgRating != null
                ? BigDecimal.valueOf(avgRating).setScale(2, RoundingMode.HALF_UP)
                : null;

        // 6. Thống kê chi tiết từng khóa học
        List<CourseStatsDetailResponse> courseStats = visibleCourses.stream()
                .map(c -> mapToCourseStatsDetail(c, canViewPrivate))
                .collect(Collectors.toList());

        int totalReviews = visibleCourses.stream()
                .mapToInt(c -> c.getTotalReviews() != null ? c.getTotalReviews() : 0)
                .sum();

        // 7. Build response
        return InstructorStatsResponse.builder()
                .totalRevenue(totalRevenue)
                .totalStudents(totalStudents != null ? totalStudents.intValue() : 0)
                .totalCourses(totalCourses)
                .averageRating(averageRating)
                .courseStats(courseStats)
                .totalReviews(totalReviews)
                .build();
    }

    // Helper method: Convert Course entity sang CourseStatsDetail
    private CourseStatsDetailResponse mapToCourseStatsDetail(Course course, boolean includeRevenue) {
        BigDecimal revenue = includeRevenue
                ? paymentRequestRepository.calculateRevenueByCourse(course.getId())
                : null;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String createdAt = course.getCreatedAt() != null
                ? course.getCreatedAt().format(formatter)
                : null;

        return CourseStatsDetailResponse.builder()
                .courseId(course.getId())
                .courseTitle(course.getTitle())
                .courseThumbnail(course.getThumbnailUrl())
                .coursePrice(course.getPrice())
                .courseStatus(course.getStatus() != null ? course.getStatus().name() : "DRAFT")
                .revenue(revenue)
                .totalEnrollments(course.getTotalEnrollments())
                .averageRating(course.getAverageRating())
                .totalReviews(course.getTotalReviews())
                .createdAt(createdAt)
                .build();
    }
}
