package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.DTO.FilePageQuery;
import org.example.VO.FileVO;
import org.example.entity.UploadFile;
import org.example.response.Result;
import org.example.service.UploadFileService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.util.*;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/upload")
@Tag(name = "文件接口", description = "上传 / 下载")
public class UploadFileController {

    private final UploadFileService uploadFileService;

    @PutMapping(value = "/file/{fileId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "更新文件", description = "form-data，key 为 file")
    public Result<Map<String, Object>> update(@PathVariable Long fileId, @RequestParam("file") @Parameter(description = "上传的文件") MultipartFile file) {
        try {
            UploadFile old = uploadFileService.getById(fileId);
            if (old == null) {
                return Result.error("文件不存在");
            }

            Map<String, Object> result = uploadFileService.handleOneFile(file);
            result.put("fileId", fileId);
            result.put("oldurl", old.getFilePath());
            uploadFileService.updateFile(result);
            return Result.success(result, "更新成功");

        } catch (IOException e) {
            log.error("更新失败:{}", e.getMessage());
            return Result.error("更新失败");
        }
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传文件", description = "form-data，key 为 file")
    public Result<Map<String, Object>> upload(@RequestParam("file") @Parameter(description = "上传的文件") MultipartFile file) {
        try {
            Map<String, Object> result =  uploadFileService.handleOneFile(file);

            uploadFileService.saveFile(result);

            return Result.success("上传成功");

        } catch (IOException e) {
            log.error("上传失败:{}", e.getMessage());
            return  Result.error("上传失败");
        }
    }

    @GetMapping(value = "/file")
    @Operation(summary = "查询文件列表", description = "json")
    public Result<Page<FileVO>> getFile(@Validated FilePageQuery query) {
        Page<FileVO> result =  uploadFileService.getFileList(query);
        return Result.success(result);

    }

    @GetMapping(value = "/file/{fileId}")
    @Operation(summary = "根据id查文件", description = "json")
    public Result<FileVO> get_file_by_id(@PathVariable Long fileId) {
        FileVO result =  uploadFileService.getFile(fileId);
        if (result == null) {
            return Result.error(404,"文件不存在");
        }
        return Result.success(result);

    }


    @PostMapping(value = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "批量上传文件", description = "form-data，key 为 files，可多选")
    public Result<Map<String, Object>> uploadBatch(
            @RequestPart("files") @Parameter(description = "上传的文件", required = true) MultipartFile[] files) {

        if (files == null || files.length == 0) {
            return Result.error("文件列表为空");
        }

        List<Map<String, Object>> successList = new ArrayList<>();
        List<Map<String, Object>> failList = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                Map<String, Object> result = uploadFileService.handleOneFile(file);
                successList.add(result);
            } catch (Exception e) {
                Map<String, Object> err = new HashMap<>();
                err.put("originalName", file.getOriginalFilename());
                err.put("reason", e.getMessage());
                failList.add(err);
            }
        }
        uploadFileService.saveFileBatch(successList);

        Map<String, Object> resp = new HashMap<>();
        resp.put("total", files.length);
        resp.put("successCount", successList.size());
        resp.put("failCount", failList.size());
        resp.put("success", successList);
        resp.put("fail", failList);
        return Result.success(resp);
    }
}


