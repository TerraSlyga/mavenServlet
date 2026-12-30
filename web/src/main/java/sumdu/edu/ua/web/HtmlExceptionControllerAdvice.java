package sumdu.edu.ua.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice(annotations = Controller.class)
public class HtmlExceptionControllerAdvice {

    private static final Logger log = LoggerFactory.getLogger(HtmlExceptionControllerAdvice.class);

    @ExceptionHandler(Exception.class)
    public String handleHtmlException(Exception ex, RedirectAttributes redirectAttributes) {
        log.warn("HTML MVC controller error: {}", ex.getMessage());
        redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        return "redirect:/404";
    }
}
