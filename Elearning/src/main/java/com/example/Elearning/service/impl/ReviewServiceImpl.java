package com.example.Elearning.service.impl;

import com.example.Elearning.dto.PageResponse;
import com.example.Elearning.dto.request.CreateReviewRequest;
import com.example.Elearning.dto.response.ProgressResponse;
import com.example.Elearning.dto.response.ReviewResponse;
import com.example.Elearning.entity.Review;
import com.example.Elearning.entity.User;
import com.example.Elearning.entity.Course;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.ReviewMapper;
import com.example.Elearning.repository.CourseRepository;
import com.example.Elearning.repository.ReviewRepository;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.LessonRepository;
import com.example.Elearning.repository.UserRepository;
import com.example.Elearning.service.CourseRatingService;
import com.example.Elearning.service.ReviewService;
import com.example.Elearning.service.LessonProgressService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Service
public class ReviewServiceImpl implements ReviewService {
    ReviewRepository reviewRepository;
    ReviewMapper reviewMapper;
    CourseRatingService courseRatingService;
    EnrollmentRepository enrollmentRepository;
    LessonProgressService lessonProgressService;
    LessonRepository lessonRepository;
    CourseRepository courseRepository;
    UserRepository userRepository;

    @Override
    @Transactional
    public ReviewResponse createReview(String userId, CreateReviewRequest createReviewRequest) {
        Course course = courseRepository.findById(createReviewRequest.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));

        // Không cho giảng viên tự đánh giá khóa học của chính mình
        if (course.getUser() != null && course.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Check if user already reviewed this course
        if (reviewRepository.existsByUser_IdAndCourse_Id(userId, createReviewRequest.getCourseId()))
            throw new AppException(ErrorCode.REVIEW_EXISTS);

        // Check if user is enrolled in the course
        if (!enrollmentRepository.existsByUser_IdAndCourse_Id(userId, createReviewRequest.getCourseId()))
            throw new AppException(ErrorCode.REVIEW_NOT_ENROLLED);

        // Check if user has completed the course (100%), và không cho đánh giá khóa rỗng 0 bài học
        ProgressResponse progress = lessonProgressService.getCourseProgress(createReviewRequest.getCourseId(), userId);
        Long totalLessonsCount = lessonRepository.countLessonsByCourse(createReviewRequest.getCourseId());
        long totalLessons = totalLessonsCount != null ? totalLessonsCount : 0;
        long completedLessons = progress.getCompletedLessonIds() != null ? progress.getCompletedLessonIds().size() : 0;

        if (totalLessons <= 0 || completedLessons < totalLessons) {
            throw new AppException(ErrorCode.REVIEW_COURSE_NOT_COMPLETED);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        Review review = new Review();
        review.setId(java.util.UUID.randomUUID().toString());
        review.setUser(user);
        review.setCourse(course);
        review.setRating(createReviewRequest.getRating());
        review.setComment(createReviewRequest.getComment());

        // Save review first
        Review savedReview = reviewRepository.save(review);

        // Then update course rating
        courseRatingService.updateCourseRating(createReviewRequest.getCourseId());

        ReviewResponse response = reviewMapper.toResponse(savedReview);
        response.setUserName(user.getUserName());
        if (user.getProfile() != null) {
            response.setAvatar(user.getProfile().getAvatar());
        }
        return response;
    }

    @Override
    public PageResponse<ReviewResponse> getReviewsForCourse(String courseId, Pageable pageable) {
        Page<Review> reviewPage = reviewRepository.findByCourse_Id(courseId, pageable);
        
        List<ReviewResponse> reviewResponses = reviewPage.stream()
                .map(review -> {
                    ReviewResponse response = reviewMapper.toResponse(review);
                    // Set userName và avatar từ user
                    if (review.getUser() != null) {
                        response.setUserName(review.getUser().getUserName());
                        // Nếu có profile, lấy avatar từ profile
                        if (review.getUser().getProfile() != null) {
                            response.setAvatar(review.getUser().getProfile().getAvatar());
                        }
                    }
                    return response;
                })
                .toList();
        
        return PageResponse.<ReviewResponse>builder()
                .content(reviewResponses)
                .totalElement(reviewPage.getTotalElements())
                .totalPages(reviewPage.getTotalPages())
                .pageNo(reviewPage.getNumber())
                .pageSize(reviewPage.getSize())
                .last(reviewPage.isLast())
                .build();
    }

    @Override
    public boolean hasUserReviewedCourse(String userId, String courseId) {
        return reviewRepository.existsByUser_IdAndCourse_Id(userId, courseId);
    }

    @Override
    public ReviewResponse getMyReview(String userId, String courseId) {
        Review review = reviewRepository.findByUser_IdAndCourse_Id(userId, courseId);
        return review != null ? reviewMapper.toResponse(review) : null;
    }
}
