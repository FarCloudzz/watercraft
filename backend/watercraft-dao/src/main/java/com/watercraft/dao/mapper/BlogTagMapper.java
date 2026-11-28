package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.dto.TagWithCountRow;
import com.watercraft.dao.entity.BlogTag;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface BlogTagMapper extends BaseMapper<BlogTag> {

    /** 标签云：带引用文章数，数量倒序 */
    @Select("""
            select t.id,
                   t.name,
                   t.slug,
                   (select count(*)
                    from blog_article_tag at
                             join blog_article a on a.id = at.article_id and a.is_deleted = 0
                    where at.tag_id = t.id) as article_count
            from blog_tag t
            order by article_count desc, t.id asc
            """)
    List<TagWithCountRow> selectWithArticleCount();

    /** 有多少篇文章引用了该标签 */
    @Select("""
            select count(*)
            from blog_article_tag at
                     join blog_article a on a.id = at.article_id and a.is_deleted = 0
            where at.tag_id = #{tagId}
            """)
    long countArticles(@Param("tagId") Long tagId);
}
