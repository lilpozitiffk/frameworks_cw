package ua.sumdu.traveler.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import ua.sumdu.traveler.service.exception.BusinessRuleException;
import ua.sumdu.traveler.service.exception.ConflictException;
import ua.sumdu.traveler.service.exception.ForbiddenOperationException;
import ua.sumdu.traveler.service.exception.NotFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView notFound(NotFoundException e, HttpServletRequest request) {
        log.info("Not found: {} {}", request.getRequestURI(), e.getMessage());
        return page("error/404", HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ModelAndView badRequest(Exception e, HttpServletRequest request) {
        log.info("Bad request: {} {}", request.getRequestURI(), e.getMessage());
        return page("error/400", HttpStatus.BAD_REQUEST, "Некоректна адреса або параметри запиту.");
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ModelAndView businessRule(BusinessRuleException e) {
        return page("error/400", HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ModelAndView forbidden(ForbiddenOperationException e) {
        return page("error/403", HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public void accessDenied(AccessDeniedException e) {
        throw e;
    }

    @ExceptionHandler(ConflictException.class)
    public ModelAndView conflict(ConflictException e) {
        log.warn("Edit conflict: {}", e.getMessage());
        return page("error/409", HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ModelAndView optimisticLock(ObjectOptimisticLockingFailureException e) {
        log.warn("Optimistic lock failure: {}", e.getMessage());
        return page("error/409", HttpStatus.CONFLICT,
                "Запис щойно змінив інший користувач. Відкрийте сторінку ще раз і повторіть зміни.");
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView unexpected(Exception e, HttpServletRequest request) throws Exception {
        if (e instanceof org.springframework.web.ErrorResponse) {
            throw e;
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), e);
        return page("error/500", HttpStatus.INTERNAL_SERVER_ERROR,
                "Сталася непередбачена помилка. Її записано в журнал, спробуйте ще раз пізніше.");
    }

    private static ModelAndView page(String view, HttpStatus status, String message) {
        ModelAndView mav = new ModelAndView(view);
        mav.setStatus(status);
        mav.addObject("status", status.value());
        mav.addObject("message", message);
        return mav;
    }
}
