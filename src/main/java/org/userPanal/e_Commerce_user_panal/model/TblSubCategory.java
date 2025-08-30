package org.userPanal.e_Commerce_user_panal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;


@Entity
@Getter
@Setter
@Table(name = "tbl_subCategory")
public class TblSubCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subcategoryTitle", unique = true, nullable = false)
    @NotBlank(message = "subCategory cannot be empty")
    private String subCategoryTitle;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private TblCategory categoryId;

    @OneToMany(mappedBy = "subCategoryId", fetch = FetchType.LAZY)
    private Set<TblProducts> productId;

    @Column(name = "is_Deleted")
    private Boolean isDeleted;

    @Column(name = "created_at")
    private Long createdAt;

    @Column(name = "updated_at")
    private Long updatedAt;


}
