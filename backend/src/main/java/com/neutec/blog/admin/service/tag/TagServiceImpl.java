package com.neutec.blog.admin.service.tag;

import com.neutec.blog.admin.dto.tag.TagItemDto;
import com.neutec.blog.admin.dto.tag.TagSearchRequestDto;
import com.neutec.blog.admin.entity.tag.Tag;
import com.neutec.blog.admin.mapper.tag.ITagMapper;
import com.neutec.blog.admin.repository.ContainsSpecification;
import com.neutec.blog.admin.repository.tag.ITagRepository;
import com.neutec.blog.admin.util.TextUtils;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TagServiceImpl implements ITagService {

    private static final Sort NAME_ORDER = Sort.by(Sort.Order.asc("name").ignoreCase());

    private final ITagRepository tagRepository;
    private final ITagMapper tagMapper;

    /**
     * 依名稱篩選，並依名稱排序（不分大小寫）。
     *
     * @param request 搜尋條件與筆數上限
     * @return 標籤清單
     */
    @Override
    @Transactional(readOnly = true)
    public List<TagItemDto> search(TagSearchRequestDto request) {
        Specification<Tag> spec = ContainsSpecification.contains("name", request.getKeyword());
        List<Tag> tags =
                tagRepository.findBy(
                        spec, query -> query.sortBy(NAME_ORDER).limit(request.getLimit()).all());
        return tagMapper.toItems(tags);
    }

    /**
     * 一次查詢所有標籤，再新增缺少的標籤；名稱不分大小寫，重複時使用第一個寫法。
     *
     * @param names 標籤名稱
     * @param userId 目前登入者的使用者 ID
     * @return 名稱對應的標籤
     */
    @Override
    @Transactional
    public Set<Tag> getTags(List<String> names, long userId) {
        if (names.isEmpty()) {
            return Set.of();
        }
        // 小寫名稱 → 輸入的名稱，依小寫名稱排序
        Map<String, String> inputs = new TreeMap<>();
        names.forEach(name -> inputs.putIfAbsent(TextUtils.toLowerCase(name), name));

        Set<Tag> tags = tagRepository.findByLowerNames(inputs.keySet());
        if (tags.size() == inputs.size()) {
            return tags;
        }
        Map<String, String> missing = new TreeMap<>(inputs);
        tags.forEach(tag -> missing.remove(TextUtils.toLowerCase(tag.getName())));
        insertTags(missing.values(), userId);
        return tagRepository.findByLowerNames(inputs.keySet());
    }

    /**
     * 新增標籤；其他人已同時新增的標籤會略過。
     *
     * @param names 標籤名稱
     * @param userId 建立者的使用者 ID
     */
    private void insertTags(Collection<String> names, long userId) {
        names.forEach(name -> tagRepository.insertIfAbsent(name, userId));
    }
}
