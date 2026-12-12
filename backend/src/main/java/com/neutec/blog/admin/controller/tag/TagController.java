package com.neutec.blog.admin.controller.tag;

import com.neutec.blog.admin.dto.tag.TagItemDto;
import com.neutec.blog.admin.dto.tag.TagSearchRequestDto;
import com.neutec.blog.admin.service.tag.ITagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tags", description = "標籤")
@RestController
@RequestMapping("/api/v1/tags")
@RequiredArgsConstructor
public class TagController {

    private final ITagService tagService;

    /**
     * 查詢既有標籤，供輸入時選擇。
     *
     * @param request 搜尋條件與筆數上限
     * @return 標籤清單
     */
    @Operation(operationId = "searchTags", summary = "查詢既有標籤")
    @GetMapping
    public List<TagItemDto> search(@Valid @ParameterObject TagSearchRequestDto request) {
        return tagService.search(request);
    }
}
