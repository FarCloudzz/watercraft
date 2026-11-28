package com.watercraft.dao.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文章-标签关联。
 *
 * <p>{@code blog_article_tag} 是复合主键的中间表，没有实体：
 * 用 BaseMapper 的 CRUD 没意义，直接写三条 SQL 更清楚。
 */
public interface BlogArticleTagMapper {

    @Delete("delete from blog_article_tag where article_id = #{articleId}")
    int deleteByArticleId(@Param("articleId") Long articleId);

    @Insert("insert into blog_article_tag (article_id, tag_id) values (#{articleId}, #{tagId})")
    int insertLink(@Param("articleId") Long articleId, @Param("tagId") Long tagId);

    @Select("select tag_id from blog_article_tag where article_id = #{articleId}")
    List<Long> selectTagIds(@Param("articleId") Long articleId);
}
