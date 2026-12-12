package com.neutec.blog.admin.mapper.tag;

import com.neutec.blog.admin.dto.tag.TagItemDto;
import com.neutec.blog.admin.entity.tag.Tag;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper
public interface ITagMapper {

    /**
     * 轉換為標籤清單。
     *
     * @param tags 標籤
     * @return 標籤清單
     */
    List<TagItemDto> toItems(List<Tag> tags);
}
