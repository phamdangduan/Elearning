package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CompleteLessonRequest;
import com.example.Elearning.dto.response.ProgressResponse;
import com.example.Elearning.entity.LessonProgress;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.LessonProgressRepository;
import com.example.Elearning.repository.LessonRepository;
import com.example.Elearning.service.LessonProgressService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import com.example.Elearning.entity.User;
import com.example.Elearning.entity.Lesson;


@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class LessonProgressServiceImpl implements LessonProgressService {
    LessonProgressRepository lessonProgressRepository;
    EnrollmentRepository enrollmentRepository;
    LessonRepository lessonRepository;

    @Override
    public Void completeLesson(String userId, CompleteLessonRequest request) {
        // 1. Kiểm tra đã enroll vào khóa học chưa
        boolean isEnrolled = enrollmentRepository.existsByUser_IdAndCourse_Id(userId, request.getCourseId());
        if (!isEnrolled) {
            throw new AppException(ErrorCode.REGISTERED);
        }

        // 2. Xác thực bài học thuộc đúng chương và khóa học (chặn bơm tiến độ giả từ khóa khác)
        Lesson lesson = lessonRepository.findById(request.getLessonId())
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));
        if (lesson.getSection() == null
                || !lesson.getSection().getId().equals(request.getSectionId())
                || lesson.getSection().getCourse() == null
                || !lesson.getSection().getCourse().getId().equals(request.getCourseId())) {
            throw new AppException(ErrorCode.INVALID_PARAMETER);
        }

        // 3. Nếu đã hoàn thành bài này rồi thì bỏ qua (idempotent)
        if (lessonProgressRepository.existsByUser_IdAndLesson_Id(userId, request.getLessonId())) {
            return null;
        }

        // 4. Lưu tiến độ bài học
        LessonProgress progress = new LessonProgress();
        progress.setId(UUID.randomUUID().toString());

        User user = new User();
        user.setId(userId);
        progress.setUser(user);
        progress.setCourse(lesson.getSection().getCourse());
        progress.setSection(lesson.getSection());
        progress.setLesson(lesson);

        lessonProgressRepository.save(progress);

        return null;
    }

    @Override
    public ProgressResponse getCourseProgress(String courseId, String userId) {
        log.info("Getting progress for userId={}, courseId={}", userId, courseId);
        
        List<LessonProgress> lessonProgresses = lessonProgressRepository
                .findByUser_IdAndCourse_Id(userId, courseId);
        
        log.info("Found {} lesson progress records", lessonProgresses.size());
        
        List<String> completedLessonIds = lessonProgresses.stream()
                .filter(progress -> progress.getLesson() != null)
                .map(progress -> {
                    String lessonId = progress.getLesson().getId();
                    log.info("Completed lesson: {}", lessonId);
                    return lessonId;
                })
                .toList();
        
        log.info("Total completed lesson IDs: {}", completedLessonIds.size());
        
        return ProgressResponse.builder()
                .completedLessonIds(completedLessonIds)
                .build();
    }
    

}
