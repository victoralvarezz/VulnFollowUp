package es.dam.vulnfollowup.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class GestorErrores {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> gestionarError(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}