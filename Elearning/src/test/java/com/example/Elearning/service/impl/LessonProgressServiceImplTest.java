package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CompleteLessonRequest;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.Lesson;
import com.example.Elearning.entity.Section;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.repository.EnrollmentRepository;
import com.example.Elearning.repository.LessonProgressRepository;
import com.example.Elearning.repository.LessonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LessonProgressServiceImplTest {

    @Mock
    private LessonProgressRepository lessonProgressRepository;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private LessonRepository lessonRepository;

    @InjectMocks
    private LessonProgressServiceImpl lessonProgressService;

    @Test
    void completeLesson_WithLessonFromAnotherCourse_ThrowsInvalidParameter() {
        Course otherCourse = Course.builder().id("course-B").build();
        Section otherSection = Section.builder().id("sec-B").course(otherCourse).build();
        Lesson otherLesson = Lesson.builder().id("les-B").section(otherSection).build();

        CompleteLessonRequest req = CompleteLessonRequest.builder()
                .courseId("course-A")
                .sectionId("sec-A")
                .lessonId("les-B")
                .build();

        when(enrollmentRepository.existsByUser_IdAndCourse_Id("sv-1", "course-A")).thenReturn(true);
        when(lessonRepository.findById("les-B")).thenReturn(Optional.of(otherLesson));

        AppException ex = assertThrows(AppException.class,
                () -> lessonProgressService.completeLesson("sv-1", req));

        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());
        verify(lessonProgressRepository, never()).save(any());
    }

    @Test
    void completeLesson_ValidHierarchy_SavesProgress() {
        Course course = Course.builder().id("course-A").build();
        Section section = Section.builder().id("sec-A").course(course).build();
        Lesson lesson = Lesson.builder().id("les-A").section(section).build();

        CompleteLessonRequest req = CompleteLessonRequest.builder()
                .courseId("course-A")
                .sectionId("sec-A")
                .lessonId("les-A")
                .build();

        when(enrollmentRepository.existsByUser_IdAndCourse_Id("sv-1", "course-A")).thenReturn(true);
        when(lessonRepository.findById("les-A")).thenReturn(Optional.of(lesson));
        when(lessonProgressRepository.existsByUser_IdAndLesson_Id("sv-1", "les-A")).thenReturn(false);

        assertDoesNotThrow(() -> lessonProgressService.completeLesson("sv-1", req));

        verify(lessonProgressRepository).save(any());
    }
}
