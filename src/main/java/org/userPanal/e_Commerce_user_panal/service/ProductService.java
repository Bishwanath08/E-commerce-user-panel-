package org.userPanal.e_Commerce_user_panal.service;

import org.springframework.core.io.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.userPanal.e_Commerce_user_panal.model.TblProducts;
import org.userPanal.e_Commerce_user_panal.repository.ProductRepository;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;


@Service
public class ProductService {

    private static final Logger logger = (Logger) LoggerFactory.getLogger(ProductService.class);
    @Value("${app.upload.dir}")
    private String uploadBaseDir;

    @Autowired
    private ProductRepository productRepository;

    public List<TblProducts> getProductsBySubCategory(Long subCategoryId) {
        return productRepository.findBySubCategoryId(subCategoryId);
    }

    public Resource  loadImageAsResource(String filename) {
        try {
            Path filePath = Path.of(uploadBaseDir).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() || resource.isReadable()) {
               logger.info("Successfully loaded image: {}", filePath);
                return resource;
            }else {
                logger.warn("Could not read file: {}. File does not exist or is not readable.", filename);
                return null;
            }
        } catch (MalformedURLException e){
            logger.error("Error loading image due to malformed URL: {}", filename, e);
            return null;
        } catch (Exception e) {
            logger.error("An unexpected error occurred while loading image: {}", filename, e);
            return null;
        }

    }

    public Optional<TblProducts> getProductById(Long productId) {
        return productRepository.findById(productId);
    }
}
