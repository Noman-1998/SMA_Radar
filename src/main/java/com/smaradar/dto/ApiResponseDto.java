package com.smaradar.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponseDto<T> {

    private boolean success;
    private String message;
    private T data;
    private List<CoinDataDto> coins;
    private int totalCount;
    private String dataSource;
    private LocalDateTime refreshedAt;
    private String error;

    public static <T> ApiResponseDto<T> success(T data, String message) {
        return ApiResponseDto.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .refreshedAt(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponseDto<T> error(String error) {
        return ApiResponseDto.<T>builder()
                .success(false)
                .error(error)
                .refreshedAt(LocalDateTime.now())
                .build();
    }
}
