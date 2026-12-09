package com.fitness.common.exception;

import com.fitness.common.api.Result;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** 将参数、权限、业务与运行异常转换为统一 JSON。 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> business(BusinessException error) {
        return response(error.getStatus().value(), error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> invalidBody(MethodArgumentNotValidException error) {
        FieldError field = error.getBindingResult().getFieldError();
        String message = field == null ? "请求参数不合法" : field.getField() + " " + field.getDefaultMessage();
        return response(400, message);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class,
            MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Result<Void>> invalidRequest() {
        return response(400, "请求参数不合法，请检查必填项与数据格式");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> integrityViolation() {
        return response(400, "数据重复或违反关联约束");
    }

    @ExceptionHandler(CannotAcquireLockException.class)
    public ResponseEntity<Result<Void>> databaseBusy() {
        return response(503, "数据库暂时繁忙，请稍后重试");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unexpected(Exception error) {
        if (error instanceof ErrorResponse webError) {
            int code = webError.getStatusCode().value();
            String message = switch (code) {
                case 400 -> "请求参数不完整";
                case 404 -> "请求的接口不存在";
                case 405 -> "请求方法不受支持";
                case 415 -> "请求内容类型不受支持";
                default -> "请求处理失败";
            };
            return response(code, message);
        }
        LOG.error("请求处理失败", error);
        return response(HttpStatus.INTERNAL_SERVER_ERROR.value(), "系统暂时无法处理请求");
    }

    private ResponseEntity<Result<Void>> response(int status, String message) {
        return ResponseEntity.status(status).body(Result.error(status, message));
    }
}
