package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CreatedLessonRequest;
import com.example.Elearning.dto.request.UpdateLessonRequest;
import com.example.Elearning.dto.response.CreatedLessonResponse;
import com.example.Elearning.entity.Lesson;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.LessonMapper;
import com.example.Elearning.repository.LessonProgressRepository;
import com.example.Elearning.repository.LessonRepository;
import com.example.Elearning.service.LessonService;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
@Slf4j

public class LessonServiceImpl implements LessonService {

    LessonMapper lessonMapper;
    LessonRepository lessonRepository;
    LessonProgressRepository lessonProgressRepository;
    SectionServiceImpl sectionService;

    @Override
    public CreatedLessonResponse createdLesson(String sectionId,String instructorId, CreatedLessonRequest request) {
        var section = sectionService.getSectionById(sectionId);
        if (!section.getCourse().getUser().getId().equals(instructorId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        var lesson = lessonMapper.toEntity(request);
        lesson.setSection(section);
        int nextOrderIndex = lessonRepository.findMaxOrderIndexBySectionId(sectionId) + 1;
        lesson.setOrderIndex(nextOrderIndex);
        var saved = lessonRepository.save(lesson);
        sectionService.evictCourseCache(section.getCourse().getId());
        return lessonMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public Void deleteLesson(String lessonId,String instructorId) {
        var lesson = this.getLessonById(lessonId);

        if (!lesson.getSection().getCourse().getUser().getId().equals(instructorId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        String courseId = lesson.getSection().getCourse().getId();
        lessonProgressRepository.deleteByLessonId(lessonId);
        lessonRepository.delete(lesson);
        sectionService.evictCourseCache(courseId);
        return null;
    }

    @Override
    public CreatedLessonResponse updateLesson(String lessonId,String instructorId, UpdateLessonRequest request) {
        var lesson = this.getLessonById(lessonId);
        if (!lesson.getSection().getCourse().getUser().getId().equals(instructorId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            lesson.setTitle(request.getTitle().trim());
        }
        if (request.getContentType() != null) {
            lesson.setContentType(request.getContentType());
        }
        if (request.getContentUrl() != null) {
            lesson.setContentUrl(request.getContentUrl());
        }
        if (request.getDurationInSeconds() != null) {
            lesson.setDurationInSeconds(request.getDurationInSeconds());
        }
        if (request.getOrderIndex() != null) {
            lesson.setOrderIndex(request.getOrderIndex());
        }
        var saved = lessonRepository.save(lesson);
        sectionService.evictCourseCache(lesson.getSection().getCourse().getId());
        return lessonMapper.toResponse(saved);
    }

    private Lesson getLessonById(String lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND));
    }
}
