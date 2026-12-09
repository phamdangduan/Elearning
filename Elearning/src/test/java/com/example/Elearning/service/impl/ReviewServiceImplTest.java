package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CreateReviewRequest;
import com.example.Elearning.dto.response.ProgressResponse;
import com.example.Elearning.dto.response.ReviewResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.Profile;
import com.example.Elearning.entity.Review;
import com.example.Elearning.entity.User;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.ReviewMapper;
import com.example.Elearning.repository.CourseRepository;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.LessonRepository;
import com.example.Elearning.repository.ReviewRepository;
import com.example.Elearning.repository.UserRepository;
import com.example.Elearning.service.CourseRatingService;
import com.example.Elearning.service.LessonProgressService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private ReviewMapper reviewMapper;
    @Mock
    private CourseRatingService courseRatingService;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private LessonProgressService lessonProgressService;
    @Mock
    private LessonRepository lessonRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    @Test
    void createReview_ByCourseOwner_ThrowsUnauthorized() {
        User owner = new User();
        owner.setId("gv-1");
        Course course = Course.builder().id("c-1").user(owner).build();
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));

        CreateReviewRequest req = CreateReviewRequest.builder().courseId("c-1").rating(5).comment("Self 5*").build();

        AppException ex = assertThrows(AppException.class, () -> reviewService.createReview("gv-1", req));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void createReview_WhenCourseHasZeroLessons_ThrowsNotCompleted() {
        User owner = new User();
        owner.setId("gv-1");
        Course course = Course.builder().id("c-1").user(owner).build();

        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));
        when(reviewRepository.existsByUser_IdAndCourse_Id("sv-1", "c-1")).thenReturn(false);
        when(enrollmentRepository.existsByUser_IdAndCourse_Id("sv-1", "c-1")).thenReturn(true);
        when(lessonProgressService.getCourseProgress("c-1", "sv-1"))
                .thenReturn(ProgressResponse.builder().completedLessonIds(List.of()).build());
        when(lessonRepository.countLessonsByCourse("c-1")).thenReturn(0L);

        CreateReviewRequest req = CreateReviewRequest.builder().courseId("c-1").rating(5).comment("Nice").build();

        AppException ex = assertThrows(AppException.class, () -> reviewService.createReview("sv-1", req));
        assertEquals(ErrorCode.REVIEW_COURSE_NOT_COMPLETED, ex.getErrorCode());
    }

    @Test
    void createReview_Success_PopulatesUserNameAndAvatar() {
        User owner = new User();
        owner.setId("gv-1");
        Course course = Course.builder().id("c-1").user(owner).build();

        Profile profile = new Profile();
        profile.setAvatar("https://cdn.example.com/sv.png");
        User student = new User();
        student.setId("sv-1");
        student.setUserName("HocVienA");
        student.setProfile(profile);

        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));
        when(reviewRepository.existsByUser_IdAndCourse_Id("sv-1", "c-1")).thenReturn(false);
        when(enrollmentRepository.existsByUser_IdAndCourse_Id("sv-1", "c-1")).thenReturn(true);
        when(lessonProgressService.getCourseProgress("c-1", "sv-1"))
                .thenReturn(ProgressResponse.builder().completedLessonIds(List.of("l1", "l2")).build());
        when(lessonRepository.countLessonsByCourse("c-1")).thenReturn(2L);
        when(userRepository.findById("sv-1")).thenReturn(Optional.of(student));
        when(reviewRepository.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewMapper.toResponse(any(Review.class))).thenReturn(ReviewResponse.builder().rating(5).build());

        CreateReviewRequest req = CreateReviewRequest.builder().courseId("c-1").rating(5).comment("Great!").build();
        ReviewResponse res = reviewService.createReview("sv-1", req);

        assertEquals("HocVienA", res.getUserName());
        assertEquals("https://cdn.example.com/sv.png", res.getAvatar());
        verify(courseRatingService).updateCourseRating("c-1");
    }
}
