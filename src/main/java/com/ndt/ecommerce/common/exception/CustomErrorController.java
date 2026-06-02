package com.ndt.ecommerce.common.exception;

import com.ndt.ecommerce.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<ApiResponse<Object>> handleError(HttpServletRequest request) {
        Integer statusCode = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
        if (statusCode != null && statusCode == 404) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Endpoint not found"));
        }
        
        Exception exception = (Exception) request.getAttribute("jakarta.servlet.error.exception");
        String message = "Internal server error";
        if (statusCode != null && statusCode == 401) {
             message = "Unauthorized";
        } else if (statusCode != null && statusCode == 403) {
             message = "Access denied";
        }
        
        return ResponseEntity.status(statusCode != null ? statusCode : 500)
                .body(ApiResponse.error(message));
    }
}
