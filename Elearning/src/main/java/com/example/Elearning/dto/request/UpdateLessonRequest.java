package com.example.Elearning.dto.request;

import com.example.Elearning.enums.ContentType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public class UpdateLessonRequest {
    @Size(min = 3, max = 100, message = "Title must be between 3 and 100 characters")
    String title;

    ContentType contentType;

    String contentUrl;

    @Min(value = 0, message = "Duration must be non-negative")
    Integer durationInSeconds;

    @Min(value = 0, message = "Order index must be non-negative")
    Integer orderIndex;
}