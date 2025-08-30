package org.userPanal.e_Commerce_user_panal.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.model.TblCategory;
import org.userPanal.e_Commerce_user_panal.repository.CategoryRepository;

import java.util.List;
@Service
public class CategoryService {

    @Autowired
    private CategoryRepository categoryRepository;


    public List<TblCategory> getAllCategories() {
        return categoryRepository.getAllRecordNonDeleted();
    }

    public TblCategory getCategoryById(Long id) {
        return categoryRepository.findById(id).orElse(null);
    }
}
