package org.userPanal.e_Commerce_user_panal.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.Set;

import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "tbl_category")
public class TblCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @OneToMany(mappedBy = "categoryId", fetch = FetchType.LAZY)
    private Set<TblSubCategory> subCategoryId;

    @Column(name = "is_deleted")
    private Boolean isDeleted;

    @Column(name = "created_at")
    private Long createdAt;

    @Column(name = "updated_at")
    private Long updatedAt;
}
