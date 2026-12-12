package sk.ukf.pizzeria.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class NavigationCountController {
    @GetMapping("/profile/navigation-counts")
    @ResponseBody
    public ResponseEntity<Map<String, Long>> counts(Model model) {
        long count = ((Number) model.getAttribute("orderNavCount")).longValue();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("count", count));
    }
}