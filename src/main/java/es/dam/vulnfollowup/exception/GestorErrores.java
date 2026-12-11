package es.dam.vulnfollowup.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GestorErrores {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> gestionarError(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> gestionarParametro(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body("Formato incorrecto en " + e.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> gestionarCuerpo(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body("El cuerpo JSON no tiene el formato esperado");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<String> gestionarEdicionConcurrente(OptimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("La vulnerabilidad ha cambiado. Consulta la nueva version antes de reintentar");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> gestionarIntegridad(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("La operacion entra en conflicto con los datos existentes");
    }
}
