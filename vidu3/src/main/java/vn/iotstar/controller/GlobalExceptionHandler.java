package vn.iotstar.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Pattern PRODUCT_UPDATE_PATH = Pattern.compile("^/admin/products/(\\d+)$");

    @ExceptionHandler(MultipartException.class)
    public String handleMultipartException(MultipartException exception, HttpServletRequest request,
                                           RedirectAttributes redirectAttributes, Model model) {
        logger.error("Không thể xử lý file upload: {}", exception.getMessage(), exception);
        String message = exception.getMessage() == null
                ? "Không thể xử lý file upload. Vui lòng kiểm tra dung lượng và định dạng ảnh."
                : exception.getMessage();

        String path = request.getServletPath();
        if ("/admin/products".equals(path)) {
            redirectAttributes.addFlashAttribute("error", message);
            return "redirect:/admin/products/new";
        }

        Matcher updatePath = PRODUCT_UPDATE_PATH.matcher(path);
        if (updatePath.matches()) {
            redirectAttributes.addFlashAttribute("error", message);
            return "redirect:/admin/products/" + updatePath.group(1) + "/edit";
        }

        model.addAttribute("errorMessage", message);
        return "error";
    }
}
