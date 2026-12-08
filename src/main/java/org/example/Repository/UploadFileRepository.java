package org.example.Repository;

import org.example.entity.UploadFile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;

public interface UploadFileRepository extends JpaRepository<UploadFile, String>, JpaSpecificationExecutor<UploadFile> {
    UploadFile findByFileName(String fileName);

}
