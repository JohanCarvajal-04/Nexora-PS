package ec.edu.uteq.nexora.presentacion;

import ec.edu.uteq.nexora.negocio.ConflictoException;
import ec.edu.uteq.nexora.negocio.CredencialesNoValidasException;
import ec.edu.uteq.nexora.negocio.DatosNoValidosException;
import ec.edu.uteq.nexora.negocio.NoEncontradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {
    @ExceptionHandler
    ProblemDetail credenciales(CredencialesNoValidasException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail datos(DatosNoValidosException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail noEncontrado(NoEncontradoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail conflicto(ConflictoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
