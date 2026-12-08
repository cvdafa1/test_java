package org.example.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.example.DTO.FilePageQuery;
import org.example.Repository.UploadFileRepository;
import org.example.VO.FileVO;
import org.example.config.AppProperties;
import org.example.entity.UploadFile;
import org.example.exception.BusinessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RequiredArgsConstructor
@Service
public class UploadFileService {


    private final AppProperties appProperties;
    private final UploadFileRepository uploadFileRepository;

    private FileVO toVO(UploadFile e) {
        if  (e == null) {
            return null;
        }
        return FileVO.builder()
                .id(e.getId())
                .fileName(e.getFileName())
                .CreateTime(e.getCreateTime())
                .originalName(e.getOriginalName())
                .build();
    }


    public Map<String, Object> handleOneFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(500, "文件为空");
        }

        String originalName = file.getOriginalFilename();
        String suffix = "";
        if (originalName != null && originalName.contains(".")) {
            suffix = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
            if (!List.of(".jpg", ".png", ".pdf", ".json").contains(suffix)) {
                throw new BusinessException(500, "不支持的文件类型");
            }
        } else {
            throw new BusinessException(500, "文件缺少后缀");
        }

        // 确保目录存在
        File dir = new File(appProperties.getUploadDir());
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException(500, "创建上传目录失败");
        }

        // UUID 文件名，避免重名
        String fileName = UUID.randomUUID() + suffix;
        file.transferTo(new File(dir, fileName));

        Map<String, Object> result = new HashMap<>();
        result.put("originalName", originalName);
        result.put("fileName", fileName);
        result.put("size", file.getSize());
        result.put("contentType", file.getContentType());
        result.put("url", dir + fileName);
        return result;
    }

    public UploadFile getById(Long fileid) {
        return uploadFileRepository.findById(fileid).orElse(null);
    }

//    public List<Map<String, Object>> getFileList() {
//
//        return uploadFileRepository.findAll().stream()
////                .map(this::toVO)   // 每个实体 → 转成 VO
//                .map(e ->{
//                    Map<String, Object> result = new HashMap<>();
//                    result.put("originalName", e.getOriginalName());
//                    result.put("fileName", e.getFileName());
//                    result.put("createTime", e.getCreateTime());
//                    return result;
//                })
//                .toList();
//    }

    public Page<FileVO> getFileList(FilePageQuery q) {
        Pageable pageable = q.toPageable();          // ← 一行搞定校验 + 分页

        Specification<UploadFile> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(q.getFileName())) {
                predicates.add(cb.like(root.get("fileName"),
                        "%" + q.getFileName().trim() + "%"));
            }
            if (StringUtils.hasText(q.getOriginalName())) {
                predicates.add(cb.like(root.get("originalName"),
                        "%" + q.getOriginalName().trim() + "%"));
            }
            // 以后加筛选：照上面格式加 if 块即可

            return predicates.isEmpty()
                    ? cb.conjunction()
                    : cb.and(predicates.toArray(new Predicate[0]));
        };

        return uploadFileRepository.findAll(spec, pageable).map(this::toVO);
    }

    public FileVO getFile(Long fileId) {
        UploadFile entity = uploadFileRepository.findById(fileId).orElse(null );
        return toVO(entity);
    }

    public UploadFile saveFile(Map<String, Object> info) {
        UploadFile entity = UploadFile.builder()
                .fileName((String) info.get("fileName"))
                .filePath(appProperties.getUploadDir() + info.get("fileName"))
                .createTime(LocalDateTime.now())
                .originalName((String) info.get("originalName"))
                .build();
        return uploadFileRepository.save(entity);
    }


    public UploadFile updateFile(Map<String, Object> info) {
        // 删除文件
        String path = info.get("oldurl").toString();
        boolean deleted = new File(path).delete();
        if (!deleted) {
            // 文件可能已被手动删/路径不对，记日志即可，别影响主流程
            log.warn("物理文件删除失败或不存在: {}", path);
        }
        UploadFile entity = UploadFile.builder()
                .id((Long) info.get("fileId"))
                .fileName((String) info.get("fileName"))
                .filePath(appProperties.getUploadDir() + info.get("fileName"))
                .createTime(LocalDateTime.now())
                .originalName(info.get("originalName").toString())
                .build();
        return uploadFileRepository.save(entity);
    }



    public List<UploadFile> saveFileBatch(List<Map<String, Object>> info_list) {
        List<UploadFile> list = new ArrayList<>();
        for (Map<String, Object> info : info_list) {
            UploadFile entity = UploadFile.builder()
                    .fileName((String) info.get("fileName"))
                    .filePath(appProperties.getUploadDir() + info.get("fileName"))
                    .createTime(LocalDateTime.now())
                    .originalName(info.get("originalName").toString())
                    .build();
            list.add(entity);
        }
        return uploadFileRepository.saveAll(list);
    }
}
