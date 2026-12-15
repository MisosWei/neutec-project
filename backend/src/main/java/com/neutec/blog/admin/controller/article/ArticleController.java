package com.neutec.blog.admin.controller.article;

import com.neutec.blog.admin.annotation.CurrentUserId;
import com.neutec.blog.admin.dto.article.ArticleCreateRequestDto;
import com.neutec.blog.admin.dto.article.ArticleDetailDto;
import com.neutec.blog.admin.dto.article.ArticleListItemDto;
import com.neutec.blog.admin.dto.article.ArticleSearchRequestDto;
import com.neutec.blog.admin.dto.article.ArticleUpdateRequestDto;
import com.neutec.blog.admin.dto.common.PageResponseDto;
import com.neutec.blog.admin.service.article.IArticleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Articles", description = "文章管理")
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final IArticleService articleService;

    /**
     * 依標題、狀態與建立日期搜尋文章，分頁回傳。
     *
     * @param request 搜尋與分頁條件
     * @return 文章列表
     */
    @Operation(operationId = "searchArticles", summary = "查詢文章列表")
    @GetMapping
    public PageResponseDto<ArticleListItemDto> search(
            @Valid @ParameterObject ArticleSearchRequestDto request) {
        return articleService.search(request);
    }

    /**
     * 取得文章詳細資料。
     *
     * @param id 文章 ID
     * @return 文章詳細資料
     */
    @Operation(operationId = "getArticle", summary = "取得文章詳細資料")
    @GetMapping("/{id}")
    public ArticleDetailDto get(@PathVariable long id) {
        return articleService.get(id);
    }

    /**
     * 以目前登入者為作者新增文章，回傳 201 與文章網址。
     *
     * @param request 文章內容
     * @param userId 目前登入者的使用者 ID
     * @return 新增的文章
     */
    @Operation(operationId = "createArticle", summary = "新增文章")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ResponseEntity<ArticleDetailDto> create(
            @Valid @RequestBody ArticleCreateRequestDto request, @CurrentUserId long userId) {
        ArticleDetailDto article = articleService.create(request, userId);
        return ResponseEntity.created(URI.create("/api/v1/articles/" + article.getId()))
                .body(article);
    }

    /**
     * 編輯目前登入者的文章。
     *
     * @param id 文章 ID
     * @param request 修改後的內容與版本號
     * @param userId 目前登入者的使用者 ID
     * @return 更新後的文章
     */
    @Operation(operationId = "updateArticle", summary = "編輯文章")
    @PutMapping("/{id}")
    public ArticleDetailDto update(
            @PathVariable long id,
            @Valid @RequestBody ArticleUpdateRequestDto request,
            @CurrentUserId long userId) {
        return articleService.update(id, request, userId);
    }

    /**
     * 刪除目前登入者的文章，回傳 204。
     *
     * @param id 文章 ID
     * @param userId 目前登入者的使用者 ID
     */
    @Operation(operationId = "deleteArticle", summary = "刪除文章")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{id}")
    public void delete(@PathVariable long id, @CurrentUserId long userId) {
        articleService.delete(id, userId);
    }
}
