package de.fewobacher.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.view.RedirectView;

@Hidden
@Controller
public class FrontendController
{
    private static final Resource CREATE_PAGE = new ClassPathResource("frontend/create.html");

    @GetMapping("/")
    public RedirectView redirectToCreate()
    {
        return new RedirectView("/create", true);
    }

    @GetMapping("/create")
    public ResponseEntity<Resource> createPage()
    {
        return ResponseEntity
                .ok()
                .contentType(MediaType.TEXT_HTML)
                .body(CREATE_PAGE);
    }
}
