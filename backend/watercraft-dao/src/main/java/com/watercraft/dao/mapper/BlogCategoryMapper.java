package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.entity.BlogCategory;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface BlogCategoryMapper extends BaseMapper<BlogCategory> {

    /**
     * 该分类下还有多少篇未删除的文章。
     * 没有物理外键，删除前必须自己查一次。
     */
    @Select("""
            select count(*)
            from blog_article
            where category_id = #{categoryId}
              and is_deleted = 0
            """)
    long countArticles(@Param("categoryId") Long categoryId);
}
