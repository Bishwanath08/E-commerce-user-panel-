package org.userPanal.e_Commerce_user_panal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.userPanal.e_Commerce_user_panal.service.CategoryService;
import org.userPanal.e_Commerce_user_panal.model.TblCategory;
import org.userPanal.e_Commerce_user_panal.service.SubCategoryService;

import java.util.List;


@Controller
public class HomeController {

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private SubCategoryService subCategoryService;


    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("showProductList", true);
        model.addAttribute("showProductDetail", false);
        model.addAttribute("contentFragment", "fragments/home_content :: homeContentFragment");
        List<TblCategory> categories = categoryService.getAllCategories();
        model.addAttribute("categories", categories);
        return "dashboard";
    }

    @GetMapping("/dashboard")
    public String viewDashboardExplicit() {
        return "dashboard";
    }

    @GetMapping("/categories/{id}")
    public String getCategoryDetails(@PathVariable Long id, Model model) {
        model.addAttribute("categoryId", id);
        return "dashboard";
    }


    @GetMapping("/auth-model")
    public String serveAuthModel() {
        return "login-signUp";
    }
}
