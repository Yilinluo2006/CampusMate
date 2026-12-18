package cn.campusmate.common;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Result<Void>> business(ResponseStatusException ex) {
        return error(ex.getStatusCode().value(), ex.getReason());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Result<Void>> invalid(MethodArgumentNotValidException ex) {
        return error(400, ex.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Result<Void>> unreadable() {
        return error(400, "请检查 JSON 请求体");
    }

    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    ResponseEntity<Result<Void>> database() {
        return error(500, "数据库操作失败");
    }

    private ResponseEntity<Result<Void>> error(int code, String message) {
        return ResponseEntity.status(code).body(new Result<>(code, message, null));
    }
}
