package org.userPanal.e_Commerce_user_panal.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import org.userPanal.e_Commerce_user_panal.repository.ProductRepository;

import java.util.List;

@Service
public class SubCategoryService {

    @Autowired
    private ProductRepository productRepo;


    public List<TblProducts> getProductsBySubCategory(Long subCatId) {
        return productRepo.findBySubCategoryId(subCatId);
    }
}
