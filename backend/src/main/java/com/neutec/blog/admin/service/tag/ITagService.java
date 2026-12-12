package com.neutec.blog.admin.service.tag;

import com.neutec.blog.admin.dto.tag.TagItemDto;
import com.neutec.blog.admin.dto.tag.TagSearchRequestDto;
import com.neutec.blog.admin.entity.tag.Tag;
import java.util.List;
import java.util.Set;

public interface ITagService {

    /**
     * 查詢既有標籤，依名稱排序。
     *
     * @param request 搜尋條件與筆數上限
     * @return 標籤清單
     */
    List<TagItemDto> search(TagSearchRequestDto request);

    /**
     * 取得名稱對應的標籤（不分大小寫），不存在的自動建立。
     *
     * @param names 標籤名稱
     * @param userId 目前登入者的使用者 ID
     * @return 名稱對應的標籤
     */
    Set<Tag> getTags(List<String> names, long userId);
}
