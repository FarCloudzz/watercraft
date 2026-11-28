package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.watercraft.dao.dto.AuthorCountRow;
import com.watercraft.dao.dto.TagBriefRow;
import com.watercraft.dao.dto.YearCountRow;
import com.watercraft.dao.entity.BlogArticle;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface BlogArticleMapper extends BaseMapper<BlogArticle> {

    /**
     * 带筛选的分页查询。
     *
     * <p>排序：置顶优先 → 发布时间倒序（草稿没有发布时间，必须 NULLS LAST）→ id 倒序。
     * 搜索只打 title / summary 两个 trigram 索引列；正文搜索留给以后的 zhparser。
     */
    @Select("""
            <script>
            select a.*
            from blog_article a
            where a.is_deleted = 0
            <if test="status != null">
                and a.status = #{status}
            </if>
            <if test="categoryId != null">
                and a.category_id = #{categoryId}
            </if>
            <if test="tagId != null">
                and exists (select 1 from blog_article_tag t where t.article_id = a.id and t.tag_id = #{tagId})
            </if>
            <if test="author != null and author != ''">
                and a.source_author = #{author}
            </if>
            <if test="keyword != null and keyword != ''">
                and (a.title ilike '%' || #{keyword} || '%'
                     or coalesce(a.summary, '') ilike '%' || #{keyword} || '%')
            </if>
            order by a.is_top desc, a.published_at desc nulls last, a.id desc
            </script>
            """)
    IPage<BlogArticle> selectPageFiltered(IPage<BlogArticle> page,
                                          @Param("status") Integer status,
                                          @Param("categoryId") Long categoryId,
                                          @Param("tagId") Long tagId,
                                          @Param("keyword") String keyword,
                                          @Param("author") String author);

    /** 目录页：按原作者聚合 */
    @Select("""
            select source_author as author, count(*) as cnt
            from blog_article
            where is_deleted = 0 and status = 1 and source_author is not null
            group by source_author
            order by cnt desc, source_author
            """)
    List<AuthorCountRow> selectAuthorCounts();

    /** 目录页：按发布年份聚合（只有手写文章才有发布日期） */
    @Select("""
            select extract(year from published_at)::int as year, count(*) as cnt
            from blog_article
            where is_deleted = 0 and status = 1 and published_at is not null
            group by 1
            order by 1 desc
            """)
    List<YearCountRow> selectYearCounts();

    @Update("update blog_article set view_count = view_count + 1 where id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    @Select("""
            select t.id, t.name, t.slug
            from blog_tag t
                     join blog_article_tag at on at.tag_id = t.id
            where at.article_id = #{articleId}
            order by t.id
            """)
    List<TagBriefRow> selectTagBriefs(@Param("articleId") Long articleId);
}
