package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CreatedLessonRequest;
import com.example.Elearning.dto.request.UpdateLessonRequest;
import com.example.Elearning.dto.response.CreatedLessonResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.Lesson;
import com.example.Elearning.entity.Section;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.ContentType;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.LessonMapper;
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
class LessonServiceImplTest {

    @Mock
    private LessonMapper lessonMapper;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SectionServiceImpl sectionService;

    @InjectMocks
    private LessonServiceImpl lessonService;

    private Section buildSection(String sectionId, String courseId, String instructorId) {
        User owner = new User();
        owner.setId(instructorId);
        Course course = Course.builder().id(courseId).user(owner).build();
        return Section.builder().id(sectionId).course(course).title("Sec 1").build();
    }

    @Test
    void createdLesson_UsesMaxOrderIndexPlusOne() {
        Section section = buildSection("sec-1", "course-1", "gv-1");
        CreatedLessonRequest req = CreatedLessonRequest.builder()
                .title("Bai 4")
                .contentType(ContentType.VIDEO)
                .contentUrl("https://cdn.example.com/v4.mp4")
                .durationInSeconds(300)
                .build();
        Lesson entity = Lesson.builder().title("Bai 4").build();

        when(sectionService.getSectionById("sec-1")).thenReturn(section);
        when(lessonMapper.toEntity(req)).thenReturn(entity);
        when(lessonRepository.findMaxOrderIndexBySectionId("sec-1")).thenReturn(3);
        when(lessonRepository.save(entity)).thenReturn(entity);
        when(lessonMapper.toResponse(entity)).thenReturn(CreatedLessonResponse.builder().title("Bai 4").build());

        lessonService.createdLesson("sec-1", "gv-1", req);

        assertEquals(4, entity.getOrderIndex());
        verify(sectionService).evictCourseCache("course-1");
    }

    @Test
    void updateLesson_UpdatesProvidedFieldsAndPreservesNullFields() {
        Section section = buildSection("sec-1", "course-1", "gv-1");
        Lesson existing = Lesson.builder()
                .id("les-1")
                .section(section)
                .title("Old Title")
                .contentType(ContentType.VIDEO)
                .contentUrl("https://cdn.example.com/old.mp4")
                .durationInSeconds(600)
                .orderIndex(1)
                .build();

        UpdateLessonRequest req = UpdateLessonRequest.builder()
                .title(null) // keep old title
                .contentUrl("https://cdn.example.com/new.mp4")
                .durationInSeconds(900)
                .build();

        when(lessonRepository.findById("les-1")).thenReturn(Optional.of(existing));
        when(lessonRepository.save(existing)).thenReturn(existing);
        when(lessonMapper.toResponse(existing)).thenReturn(CreatedLessonResponse.builder().id("les-1").build());

        lessonService.updateLesson("les-1", "gv-1", req);

        assertEquals("Old Title", existing.getTitle());
        assertEquals(ContentType.VIDEO, existing.getContentType());
        assertEquals("https://cdn.example.com/new.mp4", existing.getContentUrl());
        assertEquals(900, existing.getDurationInSeconds());
        assertEquals(1, existing.getOrderIndex());
        verify(sectionService).evictCourseCache("course-1");
    }

    @Test
    void updateLesson_ByAnotherInstructor_ThrowsUnauthorized() {
        Section section = buildSection("sec-1", "course-1", "gv-1");
        Lesson existing = Lesson.builder().id("les-1").section(section).title("Bai 1").build();
        when(lessonRepository.findById("les-1")).thenReturn(Optional.of(existing));

        AppException ex = assertThrows(AppException.class, () ->
                lessonService.updateLesson("les-1", "gv-other", UpdateLessonRequest.builder().title("Hack").build()));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
        verify(lessonRepository, never()).save(any());
    }
}
