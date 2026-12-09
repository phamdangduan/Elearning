package com.example.Elearning.service.impl;

import com.example.Elearning.controller.AdminCourseController;
import com.example.Elearning.dto.request.UpdateBankAccountRequest;
import com.example.Elearning.dto.response.BankAccountResponse;
import com.example.Elearning.entity.Category;
import com.example.Elearning.entity.Course;
import com.example.Elearning.entity.InstructorBankAccount;
import com.example.Elearning.entity.User;
import com.example.Elearning.enums.CourseStatus;
import com.example.Elearning.enums.PaymentStatus;
import com.example.Elearning.exception.AppException;
import com.example.Elearning.exception.ErrorCode;
import com.example.Elearning.mapper.BankAccountMapper;
import com.example.Elearning.mapper.CategoryMapper;
import com.example.Elearning.mapper.CourseMapper;
import com.example.Elearning.repository.*;
import com.example.Elearning.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SafeDeleteAndBankAccountTest {

    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private PaymentRequestRepository paymentRequestRepository;
    @Mock private CourseMapper courseMapper;
    @Mock private UserRepository userRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private CategoryMapper categoryMapper;
    @Mock private FileStorageService fileStorageService;
    @Mock private BankAccountMapper bankAccountMapper;
    @Mock private BankAccountRepository bankAccountRepository;

    @Test
    void deleteCourse_WithConfirmedPayments_ArchivesInsteadOfDeleting() {
        CourseServiceImpl service = new CourseServiceImpl(
                courseRepository, enrollmentRepository, reviewRepository,
                lessonProgressRepository, paymentRequestRepository,
                courseMapper, userRepository, categoryRepository
        );
        User owner = new User();
        owner.setId("gv-1");
        Course course = Course.builder().id("c-1").user(owner).status(CourseStatus.PUBLISHED).build();

        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));
        when(paymentRequestRepository.existsByCourseIdAndStatus("c-1", PaymentStatus.CONFIRMED)).thenReturn(true);
        when(enrollmentRepository.countByCourse_Id("c-1")).thenReturn(2);

        service.deleteCourse("c-1", "gv-1");

        assertEquals(CourseStatus.ARCHIVED, course.getStatus());
        verify(courseRepository).save(course);
        verify(courseRepository, never()).delete(any(Course.class));
        verify(paymentRequestRepository, never()).deleteByCourseId(anyString());
    }

    @Test
    void deleteCourse_WithoutPaymentsOrEnrollments_DeletesInSafeFkOrder() {
        CourseServiceImpl service = new CourseServiceImpl(
                courseRepository, enrollmentRepository, reviewRepository,
                lessonProgressRepository, paymentRequestRepository,
                courseMapper, userRepository, categoryRepository
        );
        User owner = new User();
        owner.setId("gv-1");
        Course course = Course.builder().id("c-draft").user(owner).status(CourseStatus.DRAFT).build();

        when(courseRepository.findById("c-draft")).thenReturn(Optional.of(course));
        when(paymentRequestRepository.existsByCourseIdAndStatus("c-draft", PaymentStatus.CONFIRMED)).thenReturn(false);
        when(enrollmentRepository.countByCourse_Id("c-draft")).thenReturn(0);

        service.deleteCourse("c-draft", "gv-1");

        InOrder inOrder = inOrder(lessonProgressRepository, paymentRequestRepository, courseRepository);
        inOrder.verify(lessonProgressRepository).deleteByCourseId("c-draft");
        inOrder.verify(paymentRequestRepository).deleteByCourseId("c-draft");
        inOrder.verify(courseRepository).delete(course);
    }

    @Test
    void deleteCategory_FlushesDbBeforeDeletingCloudinaryFile() {
        CategoryServiceImpl service = new CategoryServiceImpl(categoryRepository, categoryMapper, fileStorageService);
        Category cat = Category.builder().id("cat-1").name("Backend").iconPublicId("categories/img1").build();
        Course course = Course.builder().id("c-1").categories(new ArrayList<>(List.of(cat))).build();
        cat.setCourses(new ArrayList<>(List.of(course)));

        when(categoryRepository.findById("cat-1")).thenReturn(Optional.of(cat));

        service.deleteCategory("cat-1");

        assertTrue(course.getCategories().isEmpty());
        InOrder inOrder = inOrder(categoryRepository, fileStorageService);
        inOrder.verify(categoryRepository).delete(cat);
        inOrder.verify(categoryRepository).flush();
        inOrder.verify(fileStorageService).deleteFile("categories/img1");
    }

    @Test
    void updateBankAccount_WithOnlyQrCodeUrl_PreservesRequiredBankFields() {
        InstructorBankAccountServiceImpl service = new InstructorBankAccountServiceImpl(
                bankAccountMapper, bankAccountRepository, userRepository
        );
        InstructorBankAccount existing = InstructorBankAccount.builder()
                .id("ba-1")
                .userId("gv-1")
                .bankName("MBBank")
                .accountNumber("0123456789")
                .accountName("NGUYEN VAN A")
                .isPrimary(true)
                .build();

        UpdateBankAccountRequest req = UpdateBankAccountRequest.builder()
                .qrCodeUrl("https://cdn.example.com/new-qr.png")
                .build();

        when(bankAccountRepository.findById("ba-1")).thenReturn(Optional.of(existing));
        when(bankAccountRepository.save(existing)).thenReturn(existing);
        when(bankAccountMapper.toResponse(existing)).thenReturn(new BankAccountResponse());

        service.updateBankAccount("gv-1", "ba-1", req);

        assertEquals("MBBank", existing.getBankName());
        assertEquals("0123456789", existing.getAccountNumber());
        assertEquals("NGUYEN VAN A", existing.getAccountName());
        assertEquals("https://cdn.example.com/new-qr.png", existing.getQrCodeUrl());
    }

    @Test
    void adminPatchCourse_InvalidOrNullStatus_ThrowsInvalidParameter() {
        AdminCourseController controller = new AdminCourseController(
                courseRepository, enrollmentRepository, lessonProgressRepository,
                paymentRequestRepository, courseMapper
        );
        Course course = Course.builder().id("c-1").status(CourseStatus.DRAFT).build();
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));

        Map<String, Object> badBody = new HashMap<>();
        badBody.put("status", "INVALID_STATUS");

        AppException ex = assertThrows(AppException.class, () -> controller.patchCourse("c-1", badBody));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex.getErrorCode());

        Map<String, Object> nullBody = new HashMap<>();
        nullBody.put("status", null);
        AppException ex2 = assertThrows(AppException.class, () -> controller.patchCourse("c-1", nullBody));
        assertEquals(ErrorCode.INVALID_PARAMETER, ex2.getErrorCode());
    }
}
