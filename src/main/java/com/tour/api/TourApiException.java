package com.tour.api;

// TourAPI 호출 실패(네트워크 오류, 인증키 오류, 응답 형식 오류 등)
public class TourApiException extends Exception {
    private static final long serialVersionUID = 1L;

    public TourApiException(String message) {
        super(message);
    }

    public TourApiException(String message, Throwable cause) {
        super(message, cause);
    }
}
