package sk.ukf.pizzeria.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadLimit(MaxUploadSizeExceededException exception) {
        log.warn("Multipart request rejected: {}", exception.toString(), exception);
        ModelAndView view = new ModelAndView("error/413");
        view.setStatus(HttpStatus.valueOf(413));
        return view;
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ModelAndView handleBadRequest() {
        return error(HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({ResourceNotFoundException.class, EntityNotFoundException.class,
            NoHandlerFoundException.class, NoResourceFoundException.class})
    public ModelAndView handleNotFound() {
        return error(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView handleMethodNotAllowed(HttpRequestMethodNotSupportedException exception,
                                               HttpServletResponse response) {
        if (exception.getSupportedMethods() != null) {
            response.setHeader("Allow", String.join(", ", exception.getSupportedMethods()));
        }
        return error(HttpStatus.METHOD_NOT_ALLOWED);
    }

    private ModelAndView error(HttpStatus status) {
        ModelAndView modelAndView = new ModelAndView("error/" + status.value());
        modelAndView.setStatus(status);
        return modelAndView;
    }
}