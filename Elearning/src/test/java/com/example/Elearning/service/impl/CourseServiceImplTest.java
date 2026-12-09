package com.example.Elearning.service.impl;

import com.example.Elearning.dto.request.CreatedCourseRequest;
import com.example.Elearning.dto.request.UpdateCourseRequest;
import com.example.Elearning.dto.response.CourseDetailResponse;
import com.example.Elearning.dto.response.CreatedCourseResponse;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.Lesson;
import com.example.Elearning.entity.Section;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.mapper.CourseMapper;
import com.example.Elearning.mapper.CourseMapperImpl;
import com.example.Elearning.mapper.SectionMapperImpl;
import com.example.Elearning.repository.*;
import com.example.Elearning.service.FileStorageService;
import jakarta.persistence.OrderBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CourseServiceImpl courseService;

    @Test
    void createCourse_DoesNotPreAssignId_AndReturnsSavedEntityId() {
        CreatedCourseRequest req = CreatedCourseRequest.builder()
                .title("Spring Boot Pro")
                .description("Deep dive")
                .price(new BigDecimal("499000"))
                .categoryIds(List.of("cat-1"))
                .build();

        User teacher = new User();
        teacher.setId("teacher-1");
        teacher.setUserName("gv1");

        Course transientCourse = Course.builder()
                .title("Spring Boot Pro")
                .price(new BigDecimal("499000"))
                .build();

        Course savedCourse = Course.builder()
                .id("db-generated-uuid")
                .title("Spring Boot Pro")
                .price(new BigDecimal("499000"))
                .status(CourseStatus.DRAFT)
                .user(teacher)
                .build();

        when(courseMapper.toEntity(req)).thenReturn(transientCourse);
        when(categoryRepository.findAllById(List.of("cat-1"))).thenReturn(List.of());
        when(userRepository.findById("teacher-1")).thenReturn(Optional.of(teacher));
        when(courseRepository.save(any(Course.class))).thenReturn(savedCourse);
        when(courseMapper.toResponseCreated(savedCourse)).thenReturn(
                CreatedCourseResponse.builder().id("db-generated-uuid").title("Spring Boot Pro").build()
        );

        CreatedCourseResponse res = courseService.createCourse("teacher-1", req);

        ArgumentCaptor<Course> captor = ArgumentCaptor.forClass(Course.class);
        verify(courseRepository).save(captor.capture());
        assertNull(captor.getValue().getId(), "Course ID must remain null before save so @GeneratedValue persists cleanly");
        assertEquals("db-generated-uuid", res.getId());
        verify(courseMapper).toResponseCreated(savedCourse);
    }

    @Test
    void courseMapper_UpdateEntity_PreservesThumbnailWhenNull_AndMapsLessonSectionId() throws Exception {
        CourseMapperImpl mapper = new CourseMapperImpl();
        Field sectionMapperField = CourseMapperImpl.class.getDeclaredField("sectionMapper");
        sectionMapperField.setAccessible(true);
        sectionMapperField.set(mapper, new SectionMapperImpl());

        Course course = Course.builder()
                .id("c-1")
                .title("Old Title")
                .description("Old Desc")
                .thumbnailUrl("https://cdn.example.com/thumb.png")
                .price(new BigDecimal("100000"))
                .build();

        UpdateCourseRequest updateReq = UpdateCourseRequest.builder()
                .title("New Title")
                .thumbnailUrl(null)
                .build();

        mapper.updateEntity(course, updateReq);

        assertEquals("New Title", course.getTitle());
        assertEquals("Old Desc", course.getDescription());
        assertEquals("https://cdn.example.com/thumb.png", course.getThumbnailUrl());

        Section section = Section.builder().id("sec-1").title("Chuong 1").orderIndex(2).build();
        Lesson lesson = Lesson.builder().id("les-1").section(section).title("Bai 1").orderIndex(0).build();
        section.setLessons(List.of(lesson));
        course.setSections(List.of(section));

        CourseDetailResponse detail = mapper.toCourseDetailResponse(course);
        assertEquals(1, detail.getSections().size());
        assertEquals(2, detail.getSections().get(0).getOderIndex());
        assertEquals("sec-1", detail.getSections().get(0).getLessons().get(0).getSectionId());
    }

    @Test
    void sectionLessons_HasOrderByOrderIndexAsc() throws Exception {
        Field lessonsField = Section.class.getDeclaredField("lessons");
        OrderBy orderBy = lessonsField.getAnnotation(OrderBy.class);
        assertNotNull(orderBy, "Section.lessons must be annotated with @OrderBy");
        assertEquals("orderIndex ASC", orderBy.value());
    }
}
