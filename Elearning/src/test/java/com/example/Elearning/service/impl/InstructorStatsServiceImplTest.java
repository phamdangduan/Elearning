package com.example.Elearning.service.impl;

import com.example.Elearning.dto.response.InstructorStatsResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.repository.CourseRepository;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.PaymentRequestRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InstructorStatsServiceImplTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private PaymentRequestRepository paymentRequestRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @InjectMocks
    private InstructorStatsServiceImpl statsService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String userId, String role) {
        Jwt jwt = Jwt.withTokenValue("mock-jwt")
                .header("alg", "HS512")
                .claim("userId", userId)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        var auth = new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Course course(String id, CourseStatus status, Integer totalReviews) {
        return Course.builder()
                .id(id)
                .title("Course " + id)
                .status(status)
                .price(new BigDecimal("500000"))
                .totalEnrollments(10)
                .totalReviews(totalReviews)
                .build();
    }

    @Test
    void getInstructorStats_AsGuest_HidesRevenueAndDraftCourses() {
        Course published = course("c1", CourseStatus.PUBLISHED, 5);
        Course draft = course("c2", CourseStatus.DRAFT, 0);

        when(enrollmentRepository.countUniqueStudentsByInstructor("gv-1")).thenReturn(12L);
        when(courseRepository.findAllByInstructorId("gv-1")).thenReturn(List.of(published, draft));
        when(courseRepository.calculateAverageRatingByInstructor("gv-1")).thenReturn(4.8);

        InstructorStatsResponse res = statsService.getInstructorStats("gv-1");

        assertNull(res.getTotalRevenue());
        assertEquals(1, res.getTotalCourses());
        assertEquals(1, res.getCourseStats().size());
        assertEquals("c1", res.getCourseStats().get(0).getCourseId());
        assertNull(res.getCourseStats().get(0).getRevenue());
        assertEquals(5, res.getTotalReviews());
        verifyNoInteractions(paymentRequestRepository);
    }

    @Test
    void getInstructorStats_AsOtherInstructor_HidesRevenueAndDraftCourses() {
        authenticateAs("gv-other", "ROLE_TEACHER");
        Course published = course("c1", CourseStatus.PUBLISHED, 3);
        Course draft = course("c2", CourseStatus.DRAFT, 2);

        when(enrollmentRepository.countUniqueStudentsByInstructor("gv-1")).thenReturn(8L);
        when(courseRepository.findAllByInstructorId("gv-1")).thenReturn(List.of(published, draft));
        when(courseRepository.calculateAverageRatingByInstructor("gv-1")).thenReturn(4.5);

        InstructorStatsResponse res = statsService.getInstructorStats("gv-1");

        assertNull(res.getTotalRevenue());
        assertEquals(1, res.getCourseStats().size());
        assertNull(res.getCourseStats().get(0).getRevenue());
        verifyNoInteractions(paymentRequestRepository);
    }

    @Test
    void getInstructorStats_AsOwnerInstructor_ReturnsRevenueAndDraftCourses() {
        authenticateAs("gv-1", "ROLE_TEACHER");
        Course published = course("c1", CourseStatus.PUBLISHED, 5);
        Course draft = course("c2", CourseStatus.DRAFT, null);

        when(paymentRequestRepository.calculateTotalRevenueByInstructor("gv-1"))
                .thenReturn(new BigDecimal("4000000"));
        when(enrollmentRepository.countUniqueStudentsByInstructor("gv-1")).thenReturn(15L);
        when(courseRepository.countCoursesByInstructor("gv-1")).thenReturn(2L);
        when(courseRepository.findAllByInstructorId("gv-1")).thenReturn(List.of(published, draft));
        when(courseRepository.calculateAverageRatingByInstructor("gv-1")).thenReturn(4.75);
        when(paymentRequestRepository.calculateRevenueByCourse("c1")).thenReturn(new BigDecimal("4000000"));
        when(paymentRequestRepository.calculateRevenueByCourse("c2")).thenReturn(BigDecimal.ZERO);

        InstructorStatsResponse res = statsService.getInstructorStats("gv-1");

        assertEquals(new BigDecimal("4000000"), res.getTotalRevenue());
        assertEquals(2, res.getTotalCourses());
        assertEquals(2, res.getCourseStats().size());
        assertEquals(new BigDecimal("4000000"), res.getCourseStats().get(0).getRevenue());
        assertEquals(5, res.getTotalReviews());
    }

    @Test
    void getInstructorStats_AsAdmin_ReturnsFullRevenueAndAllCourses() {
        authenticateAs("admin-1", "ROLE_ADMIN");
        Course draft = course("c2", CourseStatus.DRAFT, null);

        when(paymentRequestRepository.calculateTotalRevenueByInstructor("gv-1"))
                .thenReturn(new BigDecimal("1000000"));
        when(enrollmentRepository.countUniqueStudentsByInstructor("gv-1")).thenReturn(3L);
        when(courseRepository.countCoursesByInstructor("gv-1")).thenReturn(1L);
        when(courseRepository.findAllByInstructorId("gv-1")).thenReturn(List.of(draft));
        when(courseRepository.calculateAverageRatingByInstructor("gv-1")).thenReturn(null);
        when(paymentRequestRepository.calculateRevenueByCourse("c2")).thenReturn(new BigDecimal("1000000"));

        InstructorStatsResponse res = statsService.getInstructorStats("gv-1");

        assertEquals(new BigDecimal("1000000"), res.getTotalRevenue());
        assertEquals(1, res.getCourseStats().size());
        assertEquals(0, res.getTotalReviews());
    }
}
