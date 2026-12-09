package com.example.Elearning.service.impl;

import com.example.Elearning.dto.PageResponse;
import com.example.Elearning.dto.request.EnrollmentRequest;
import com.example.Elearning.dto.response.EnrollmentStatusResponse;
import com.example.Elearning.dto.response.MyEnrollmentResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.Enrollment;
import com.example.Elearning.entity.PaymentRequest;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.enums.PaymentStatus;
import com.example.Elearning.enums.UserStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.EnrollmentMapper;
import com.example.Elearning.repository.*;
import com.example.Elearning.service.CourseEnrollmentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceImplTest {

    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private EnrollmentMapper enrollmentMapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseEnrollmentService courseEnrollmentService;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private LessonProgressRepository lessonProgressRepository;
    @Mock
    private PaymentRequestRepository paymentRequestRepository;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    @Test
    void createEnrollment_SelfEnroll_ThrowsUnauthorized() {
        User teacher = new User();
        teacher.setId("gv-1");
        teacher.setStatus(UserStatus.ACTIVE);
        Course course = Course.builder()
                .id("c-1")
                .user(teacher)
                .status(CourseStatus.PUBLISHED)
                .price(BigDecimal.ZERO)
                .build();

        when(userRepository.findById("gv-1")).thenReturn(Optional.of(teacher));
        when(enrollmentRepository.existsByUser_IdAndCourse_Id("gv-1", "c-1")).thenReturn(false);
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));

        EnrollmentRequest req = EnrollmentRequest.builder().userId("gv-1").courseId("c-1").build();
        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(req));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void getEnrollmentStatus_WhenNotEnrolledWithActivePendingPayment_ReturnsPending() {
        User student = new User();
        student.setId("sv-1");
        Course course = Course.builder().id("c-1").build();
        PaymentRequest pending = PaymentRequest.builder()
                .id("pay-1")
                .status(PaymentStatus.PENDING)
                .expiredAt(LocalDateTime.now().plusMinutes(10))
                .build();

        when(userRepository.findById("sv-1")).thenReturn(Optional.of(student));
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));
        when(enrollmentRepository.findByUser_IdAndCourse_Id("sv-1", "c-1")).thenReturn(Optional.empty());
        when(paymentRequestRepository.findFirstByStudentIdAndCourseIdAndStatusOrderByCreatedAtDesc(
                "sv-1", "c-1", PaymentStatus.PENDING)).thenReturn(Optional.of(pending));

        EnrollmentStatusResponse res = enrollmentService.getEnrollmentStatus("sv-1", "c-1");

        assertFalse(res.isEnrolled());
        assertEquals("PENDING", res.getPaymentStatus());
    }

    @Test
    void getInstructorStudents_PopulatesCompletedAndTotalLessonsAndCapsProgressAt100() {
        User student = new User();
        student.setId("sv-1");
        student.setUserName("HocVienA");
        student.setEmail("sv@example.com");
        Course course = Course.builder().id("c-1").build();
        Enrollment enrollment = new Enrollment();
        enrollment.setUser(student);
        enrollment.setCourse(course);

        when(enrollmentRepository.findAllByInstructorIdWithPaging("gv-1", PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(enrollment)));
        when(enrollmentMapper.toMyEnrollmentResponse(enrollment)).thenReturn(new MyEnrollmentResponse());
        when(lessonRepository.countLessonsByCourse("c-1")).thenReturn(4L);
        when(lessonProgressRepository.countCompletedLessonsByCourse("sv-1", "c-1")).thenReturn(5L);

        PageResponse<MyEnrollmentResponse> page = enrollmentService.getInstructorStudents("gv-1", PageRequest.of(0, 10));

        assertEquals(1, page.getContent().size());
        MyEnrollmentResponse item = page.getContent().get(0);
        assertEquals(100.0, item.getProgress());
        assertEquals(5, item.getCompletedLessons());
        assertEquals(4, item.getTotalLessons());
    }
}
