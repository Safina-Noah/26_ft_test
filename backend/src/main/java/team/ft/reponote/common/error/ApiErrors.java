package team.ft.reponote.common.error;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
  ResponseEntity<?> validation(org.springframework.web.bind.MethodArgumentNotValidException e) {
    var fields = new java.util.LinkedHashMap<String, String>();
    e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
    return ResponseEntity.badRequest().body(Map.of("code", "INVALID_INPUT", "message", "입력값을 확인해주세요.", "fieldErrors", fields));
  }

  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  ResponseEntity<?> conflict(org.springframework.dao.DataIntegrityViolationException e) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code", "DATA_CONFLICT", "message", "연결된 데이터가 변경됐어요. 새로고침 후 다시 시도해주세요."));
  }
  @ExceptionHandler(Problem.class)
  ResponseEntity<?> problem(Problem e) {
    return ResponseEntity.status(e.status).body(Map.of("code", e.code, "message", e.getMessage()));
  }

  @ExceptionHandler({
    org.springframework.web.multipart.MaxUploadSizeExceededException.class,
    IllegalArgumentException.class,
    org.springframework.http.converter.HttpMessageNotReadableException.class
  })
  ResponseEntity<?> invalid(Exception e) {
    return ResponseEntity.badRequest()
        .body(Map.of("code", "INVALID_INPUT", "message", "입력값 또는 파일 형식을 확인해주세요."));
  }
}
