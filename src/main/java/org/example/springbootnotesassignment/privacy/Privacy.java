package org.example.springbootnotesassignment.privacy;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class Privacy {
    @GetMapping("/privacy")
    public String privacy() { return "privacy"; }
}
